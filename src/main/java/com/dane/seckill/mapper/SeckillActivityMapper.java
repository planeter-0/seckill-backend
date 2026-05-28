package com.dane.seckill.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dane.seckill.entity.SeckillActivity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface SeckillActivityMapper extends BaseMapper<SeckillActivity> {

    @Update("""
            UPDATE tb_seckill_activity
            SET stock = stock - 1
            WHERE id = #{activityId}
              AND status = 1
              AND stock > 0
            """)
    int deductStock(@Param("activityId") Long activityId);
}

