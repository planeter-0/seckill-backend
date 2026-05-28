package com.dane.seckill.mq;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SeckillOrderMessage {

    private Long userId;
    private Long productId;
    private Long activityId;
    private String orderNo;
    private BigDecimal amount;
}

