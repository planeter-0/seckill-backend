package com.dane.seckill.mq;

public final class SeckillRabbitConstants {

    public static final String SECKILL_ORDER_EXCHANGE = "seckill.order.exchange";
    public static final String SECKILL_ORDER_QUEUE = "seckill.order.queue";
    public static final String SECKILL_ORDER_ROUTING_KEY = "seckill.order.create";

    private SeckillRabbitConstants() {
    }
}
