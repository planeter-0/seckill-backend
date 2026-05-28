package com.dane.seckill.controller;

import com.dane.seckill.common.Result;
import com.dane.seckill.dto.ProductCreateRequest;
import com.dane.seckill.service.ProductService;
import com.dane.seckill.vo.ProductDetailVO;
import com.dane.seckill.vo.ProductListItemVO;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @PostMapping
    public Result<Long> createProduct(@Valid @RequestBody ProductCreateRequest request) {
        return Result.success(productService.createProduct(request));
    }

    @GetMapping
    public Result<List<ProductListItemVO>> listProducts() {
        return Result.success(productService.listProducts());
    }

    @GetMapping("/{id}")
    public Result<ProductDetailVO> getProductDetail(@PathVariable Long id) {
        return Result.success(productService.getProductDetail(id));
    }
}

