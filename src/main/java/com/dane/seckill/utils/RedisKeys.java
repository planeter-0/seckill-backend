package com.dane.seckill.utils;

public final class RedisKeys {

    private RedisKeys() {
    }

    public static String productDetail(Long productId) {
        return "cache:product:detail:" + productId;
    }

    public static String seckillActivityDetail(Long activityId) {
        return "cache:seckill:activity:detail:" + activityId;
    }

    public static String seckillStock(Long activityId) {
        return "seckill:stock:" + activityId;
    }

    public static String seckillUsers(Long activityId) {
        return "seckill:users:" + activityId;
    }
}
