package com.dane.seckill.vo;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderCreateResponse {

    private Long orderId;
    private String orderNo;
    private BigDecimal amount;
    private Integer quantity;
}

