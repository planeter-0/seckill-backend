package com.dane.seckill.mq;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SeckillOrderProducer {

    private final RabbitTemplate rabbitTemplate;

    public void send(SeckillOrderMessage message) {
        rabbitTemplate.convertAndSend(
                SeckillRabbitConstants.SECKILL_ORDER_EXCHANGE,
                SeckillRabbitConstants.SECKILL_ORDER_ROUTING_KEY,
                message
        );
    }
}

