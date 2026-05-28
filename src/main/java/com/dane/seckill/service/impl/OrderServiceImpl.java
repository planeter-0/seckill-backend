package com.dane.seckill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dane.seckill.common.BusinessException;
import com.dane.seckill.dto.OrderCreateRequest;
import com.dane.seckill.entity.Order;
import com.dane.seckill.entity.Product;
import com.dane.seckill.mapper.OrderMapper;
import com.dane.seckill.mapper.ProductMapper;
import com.dane.seckill.service.OrderService;
import com.dane.seckill.utils.OrderNoUtil;
import com.dane.seckill.utils.UserContext;
import com.dane.seckill.vo.OrderCreateResponse;
import com.dane.seckill.vo.OrderVO;
import com.dane.seckill.vo.UserVO;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final ProductMapper productMapper;
    private final OrderMapper orderMapper;

    @Override
    @Transactional
    public OrderCreateResponse createOrder(OrderCreateRequest request) {
        UserVO currentUser = requireCurrentUser();

        Product product = productMapper.selectById(request.getProductId());
        if (product == null) {
            throw new BusinessException("商品不存在");
        }
        if (!Integer.valueOf(1).equals(product.getStatus())) {
            throw new BusinessException("商品已下架");
        }

        int updatedRows = productMapper.deductStock(product.getId(), request.getQuantity());
        if (updatedRows == 0) {
            throw new BusinessException("库存不足");
        }

        BigDecimal amount = product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity()));
        Order order = new Order();
        order.setUserId(currentUser.getId());
        order.setProductId(product.getId());
        order.setActivityId(null);
        order.setOrderNo(OrderNoUtil.generate(currentUser.getId()));
        order.setAmount(amount);
        order.setStatus(0);
        orderMapper.insert(order);

        return new OrderCreateResponse(order.getId(), order.getOrderNo(), order.getAmount(), request.getQuantity());
    }

    @Override
    public List<OrderVO> listMyOrders() {
        UserVO currentUser = requireCurrentUser();

        return orderMapper.selectList(new LambdaQueryWrapper<Order>()
                        .eq(Order::getUserId, currentUser.getId())
                        .orderByDesc(Order::getId))
                .stream()
                .map(order -> {
                    Product product = productMapper.selectById(order.getProductId());
                    OrderVO vo = new OrderVO();
                    vo.setId(order.getId());
                    vo.setOrderNo(order.getOrderNo());
                    vo.setProductId(order.getProductId());
                    vo.setProductName(product == null ? null : product.getName());
                    vo.setAmount(order.getAmount());
                    vo.setStatus(order.getStatus());
                    vo.setCreateTime(order.getCreateTime());
                    return vo;
                })
                .toList();
    }

    private UserVO requireCurrentUser() {
        UserVO currentUser = UserContext.getUser();
        if (currentUser == null) {
            throw new BusinessException("用户未登录");
        }
        return currentUser;
    }
}
