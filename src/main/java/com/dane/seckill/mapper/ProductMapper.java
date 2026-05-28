package com.dane.seckill.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dane.seckill.entity.Product;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface ProductMapper extends BaseMapper<Product> {

    @Update("""
            UPDATE tb_product
            SET stock = stock - #{quantity}
            WHERE id = #{productId}
              AND status = 1
              AND stock >= #{quantity}
            """)
    int deductStock(@Param("productId") Long productId, @Param("quantity") Integer quantity);
}
