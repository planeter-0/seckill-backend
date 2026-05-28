package com.dane.seckill.controller;

import com.dane.seckill.common.Result;
import com.dane.seckill.dto.OrderCreateRequest;
import com.dane.seckill.service.OrderService;
import com.dane.seckill.vo.OrderCreateResponse;
import com.dane.seckill.vo.OrderVO;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public Result<OrderCreateResponse> createOrder(@Valid @RequestBody OrderCreateRequest request) {
        return Result.success(orderService.createOrder(request));
    }

    @GetMapping("/my")
    public Result<List<OrderVO>> listMyOrders() {
        return Result.success(orderService.listMyOrders());
    }
}

