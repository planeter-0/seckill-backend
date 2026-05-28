package com.dane.seckill.service;

import com.dane.seckill.dto.SeckillActivityCreateRequest;
import com.dane.seckill.vo.OrderCreateResponse;
import com.dane.seckill.vo.SeckillActivityVO;
import java.util.List;

public interface SeckillActivityService {

    Long createActivity(SeckillActivityCreateRequest request);

    List<SeckillActivityVO> listActivities();

    SeckillActivityVO getActivityDetail(Long id);

    Integer preheatStock(Long activityId);

    OrderCreateResponse createSeckillOrder(Long activityId);
}
