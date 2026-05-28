package com.dane.seckill.vo;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class ProductListItemVO {

    private Long id;
    private String name;
    private String title;
    private BigDecimal price;
    private Integer stock;
    private Integer status;
}

