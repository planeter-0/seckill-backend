package com.dane.seckill.service;

import com.dane.seckill.dto.OrderCreateRequest;
import com.dane.seckill.vo.OrderCreateResponse;
import com.dane.seckill.vo.OrderVO;
import java.util.List;

public interface OrderService {

    OrderCreateResponse createOrder(OrderCreateRequest request);

    List<OrderVO> listMyOrders();
}

