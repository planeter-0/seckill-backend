package com.dane.seckill.mq;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dane.seckill.entity.Order;
import com.dane.seckill.mapper.OrderMapper;
import com.dane.seckill.mapper.SeckillActivityMapper;
import com.dane.seckill.utils.RedisCacheService;
import com.dane.seckill.utils.RedisKeys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

@Slf4j
@Component
@RequiredArgsConstructor
public class SeckillOrderConsumer {

    private final OrderMapper orderMapper;
    private final SeckillActivityMapper seckillActivityMapper;
    private final RedisCacheService redisCacheService;

    @Transactional
    @RabbitListener(queues = SeckillRabbitConstants.SECKILL_ORDER_QUEUE)
    public void consume(SeckillOrderMessage message) {
        Long existingOrderCount = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, message.getUserId())
                .eq(Order::getActivityId, message.getActivityId()));
        if (existingOrderCount > 0) {
            log.info("Skip duplicated seckill order message. activityId={}, userId={}",
                    message.getActivityId(), message.getUserId());
            return;
        }

        Order order = new Order();
        order.setUserId(message.getUserId());
        order.setProductId(message.getProductId());
        order.setActivityId(message.getActivityId());
        order.setOrderNo(message.getOrderNo());
        order.setAmount(message.getAmount());
        order.setStatus(0);

        try {
            orderMapper.insert(order);
        } catch (DuplicateKeyException exception) {
            log.info("Skip duplicated seckill order insert. activityId={}, userId={}",
                    message.getActivityId(), message.getUserId());
            return;
        }

        int updatedRows = seckillActivityMapper.deductStock(message.getActivityId());
        if (updatedRows == 0) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            compensateRedisPreDeduct(message.getActivityId(), message.getUserId());
            log.warn("Database stock deduction failed. activityId={}, userId={}",
                    message.getActivityId(), message.getUserId());
            return;
        }

        redisCacheService.delete(RedisKeys.seckillActivityDetail(message.getActivityId()));
    }

    private void compensateRedisPreDeduct(Long activityId, Long userId) {
        redisCacheService.incrementIfPresent(RedisKeys.seckillStock(activityId));
        redisCacheService.removeFromSet(RedisKeys.seckillUsers(activityId), String.valueOf(userId));
    }
}

