package com.dane.seckill.service;

import com.dane.seckill.dto.ProductCreateRequest;
import com.dane.seckill.vo.ProductDetailVO;
import com.dane.seckill.vo.ProductListItemVO;
import java.util.List;

public interface ProductService {

    Long createProduct(ProductCreateRequest request);

    List<ProductListItemVO> listProducts();

    ProductDetailVO getProductDetail(Long id);
}

