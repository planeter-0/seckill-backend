package com.dane.seckill.controller;

import com.dane.seckill.common.Result;
import com.dane.seckill.dto.SeckillActivityCreateRequest;
import com.dane.seckill.service.SeckillActivityService;
import com.dane.seckill.vo.OrderCreateResponse;
import com.dane.seckill.vo.SeckillActivityVO;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/seckill/activities")
@RequiredArgsConstructor
public class SeckillActivityController {

    private final SeckillActivityService seckillActivityService;

    @PostMapping
    public Result<Long> createActivity(@Valid @RequestBody SeckillActivityCreateRequest request) {
        return Result.success(seckillActivityService.createActivity(request));
    }

    @GetMapping
    public Result<List<SeckillActivityVO>> listActivities() {
        return Result.success(seckillActivityService.listActivities());
    }

    @GetMapping("/{id}")
    public Result<SeckillActivityVO> getActivityDetail(@PathVariable Long id) {
        return Result.success(seckillActivityService.getActivityDetail(id));
    }

    @PostMapping("/{id}/preheat")
    public Result<Integer> preheatStock(@PathVariable Long id) {
        return Result.success(seckillActivityService.preheatStock(id));
    }

    @PostMapping("/{id}/orders")
    public Result<OrderCreateResponse> createSeckillOrder(@PathVariable Long id) {
        return Result.success(seckillActivityService.createSeckillOrder(id));
    }
}
