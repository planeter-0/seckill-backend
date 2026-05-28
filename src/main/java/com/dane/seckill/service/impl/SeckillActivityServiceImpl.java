package com.dane.seckill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dane.seckill.common.BusinessException;
import com.dane.seckill.dto.SeckillActivityCreateRequest;
import com.dane.seckill.entity.Order;
import com.dane.seckill.entity.Product;
import com.dane.seckill.entity.SeckillActivity;
import com.dane.seckill.mapper.OrderMapper;
import com.dane.seckill.mapper.ProductMapper;
import com.dane.seckill.mapper.SeckillActivityMapper;
import com.dane.seckill.mq.SeckillOrderMessage;
import com.dane.seckill.mq.SeckillOrderProducer;
import com.dane.seckill.service.SeckillActivityService;
import com.dane.seckill.utils.OrderNoUtil;
import com.dane.seckill.utils.RedisCacheService;
import com.dane.seckill.utils.RedisKeys;
import com.dane.seckill.utils.UserContext;
import com.dane.seckill.vo.OrderCreateResponse;
import com.dane.seckill.vo.SeckillActivityVO;
import com.dane.seckill.vo.UserVO;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SeckillActivityServiceImpl implements SeckillActivityService {

    private static final Duration ACTIVITY_DETAIL_CACHE_TTL = Duration.ofMinutes(10);
    private static final Long SECKILL_SUCCESS = 0L;
    private static final Long SECKILL_STOCK_NOT_ENOUGH = 1L;
    private static final Long SECKILL_DUPLICATE_ORDER = 2L;
    private static final Long SECKILL_STOCK_NOT_PREHEATED = 3L;

    private final SeckillActivityMapper seckillActivityMapper;
    private final ProductMapper productMapper;
    private final OrderMapper orderMapper;
    private final RedisCacheService redisCacheService;
    private final StringRedisTemplate stringRedisTemplate;
    private final DefaultRedisScript<Long> seckillScript;
    private final SeckillOrderProducer seckillOrderProducer;

    @Override
    public Long createActivity(SeckillActivityCreateRequest request) {
        Product product = productMapper.selectById(request.getProductId());
        if (product == null) {
            throw new BusinessException("商品不存在");
        }
        if (!Integer.valueOf(1).equals(product.getStatus())) {
            throw new BusinessException("商品已下架，不能创建秒杀活动");
        }
        if (!request.getEndTime().isAfter(request.getBeginTime())) {
            throw new BusinessException("结束时间必须晚于开始时间");
        }

        SeckillActivity activity = new SeckillActivity();
        activity.setProductId(request.getProductId());
        activity.setSeckillPrice(request.getSeckillPrice());
        activity.setStock(request.getStock());
        activity.setBeginTime(request.getBeginTime());
        activity.setEndTime(request.getEndTime());
        activity.setStatus(request.getStatus());
        seckillActivityMapper.insert(activity);
        redisCacheService.set(RedisKeys.seckillActivityDetail(activity.getId()), toVO(activity), ACTIVITY_DETAIL_CACHE_TTL);
        return activity.getId();
    }

    @Override
    public List<SeckillActivityVO> listActivities() {
        return seckillActivityMapper.selectList(new LambdaQueryWrapper<SeckillActivity>()
                        .orderByDesc(SeckillActivity::getId))
                .stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    public SeckillActivityVO getActivityDetail(Long id) {
        String cacheKey = RedisKeys.seckillActivityDetail(id);
        SeckillActivityVO cachedActivity = redisCacheService.get(cacheKey, SeckillActivityVO.class).orElse(null);
        if (cachedActivity != null) {
            return cachedActivity;
        }

        SeckillActivity activity = seckillActivityMapper.selectById(id);
        if (activity == null) {
            throw new BusinessException("秒杀活动不存在");
        }
        SeckillActivityVO detail = toVO(activity);
        redisCacheService.set(cacheKey, detail, ACTIVITY_DETAIL_CACHE_TTL);
        return detail;
    }

    @Override
    public Integer preheatStock(Long activityId) {
        SeckillActivity activity = seckillActivityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException("秒杀活动不存在");
        }
        if (!Integer.valueOf(1).equals(activity.getStatus())) {
            throw new BusinessException("秒杀活动未启用");
        }
        LocalDateTime now = LocalDateTime.now();
        if (!activity.getEndTime().isAfter(now)) {
            throw new BusinessException("秒杀活动已结束，不能预热库存");
        }

        Duration ttl = Duration.between(now, activity.getEndTime());
        redisCacheService.setString(RedisKeys.seckillStock(activityId), String.valueOf(activity.getStock()), ttl);
        redisCacheService.delete(RedisKeys.seckillUsers(activityId));
        List<String> orderedUserIds = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                        .eq(Order::getActivityId, activityId))
                .stream()
                .map(order -> String.valueOf(order.getUserId()))
                .distinct()
                .toList();
        redisCacheService.addToSet(RedisKeys.seckillUsers(activityId), orderedUserIds, ttl);
        redisCacheService.set(RedisKeys.seckillActivityDetail(activityId), toVO(activity), ACTIVITY_DETAIL_CACHE_TTL);
        return activity.getStock();
    }

    @Override
    public OrderCreateResponse createSeckillOrder(Long activityId) {
        UserVO currentUser = requireCurrentUser();

        SeckillActivity activity = seckillActivityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException("秒杀活动不存在");
        }
        validateActivityAvailable(activity);

        executeSeckillScript(activity, currentUser);

        String orderNo = OrderNoUtil.generate(currentUser.getId());
        try {
            seckillOrderProducer.send(new SeckillOrderMessage(
                    currentUser.getId(),
                    activity.getProductId(),
                    activity.getId(),
                    orderNo,
                    activity.getSeckillPrice()
            ));
        } catch (RuntimeException exception) {
            compensateRedisPreDeduct(activityId, currentUser.getId());
            throw new BusinessException("秒杀请求排队失败，请稍后重试");
        }

        return new OrderCreateResponse(null, orderNo, activity.getSeckillPrice(), 1);
    }

    private void executeSeckillScript(SeckillActivity activity, UserVO currentUser) {
        Duration ttl = Duration.between(LocalDateTime.now(), activity.getEndTime());
        Long result = stringRedisTemplate.execute(
                seckillScript,
                List.of(RedisKeys.seckillStock(activity.getId()), RedisKeys.seckillUsers(activity.getId())),
                String.valueOf(currentUser.getId()),
                String.valueOf(Math.max(ttl.getSeconds(), 1))
        );
        Long code = result == null ? SECKILL_STOCK_NOT_PREHEATED : result;
        if (SECKILL_SUCCESS.equals(code)) {
            return;
        }
        if (SECKILL_STOCK_NOT_ENOUGH.equals(code)) {
            throw new BusinessException("秒杀库存不足");
        }
        if (SECKILL_DUPLICATE_ORDER.equals(code)) {
            throw new BusinessException("不能重复参与同一场秒杀");
        }
        if (SECKILL_STOCK_NOT_PREHEATED.equals(code)) {
            throw new BusinessException("秒杀库存尚未预热");
        }
        throw new BusinessException("秒杀请求处理失败");
    }

    private void compensateRedisPreDeduct(Long activityId, Long userId) {
        redisCacheService.incrementIfPresent(RedisKeys.seckillStock(activityId));
        redisCacheService.removeFromSet(RedisKeys.seckillUsers(activityId), String.valueOf(userId));
    }

    private void validateActivityAvailable(SeckillActivity activity) {
        if (!Integer.valueOf(1).equals(activity.getStatus())) {
            throw new BusinessException("秒杀活动未启用");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(activity.getBeginTime())) {
            throw new BusinessException("秒杀活动尚未开始");
        }
        if (now.isAfter(activity.getEndTime())) {
            throw new BusinessException("秒杀活动已结束");
        }
        if (activity.getStock() <= 0) {
            throw new BusinessException("秒杀库存不足");
        }
    }

    private SeckillActivityVO toVO(SeckillActivity activity) {
        Product product = productMapper.selectById(activity.getProductId());
        SeckillActivityVO vo = new SeckillActivityVO();
        vo.setId(activity.getId());
        vo.setProductId(activity.getProductId());
        vo.setProductName(product == null ? null : product.getName());
        vo.setProductTitle(product == null ? null : product.getTitle());
        vo.setOriginalPrice(product == null ? null : product.getPrice());
        vo.setSeckillPrice(activity.getSeckillPrice());
        vo.setStock(activity.getStock());
        vo.setBeginTime(activity.getBeginTime());
        vo.setEndTime(activity.getEndTime());
        vo.setStatus(activity.getStatus());
        return vo;
    }

    private UserVO requireCurrentUser() {
        UserVO currentUser = UserContext.getUser();
        if (currentUser == null) {
            throw new BusinessException("用户未登录");
        }
        return currentUser;
    }
}
