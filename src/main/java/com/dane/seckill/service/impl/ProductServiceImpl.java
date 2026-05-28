package com.dane.seckill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dane.seckill.common.BusinessException;
import com.dane.seckill.dto.ProductCreateRequest;
import com.dane.seckill.entity.Product;
import com.dane.seckill.mapper.ProductMapper;
import com.dane.seckill.service.ProductService;
import com.dane.seckill.utils.RedisCacheService;
import com.dane.seckill.utils.RedisKeys;
import com.dane.seckill.vo.ProductDetailVO;
import com.dane.seckill.vo.ProductListItemVO;
import java.time.Duration;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private static final Duration PRODUCT_DETAIL_CACHE_TTL = Duration.ofMinutes(30);

    private final ProductMapper productMapper;
    private final RedisCacheService redisCacheService;

    @Override
    public Long createProduct(ProductCreateRequest request) {
        Product product = new Product();
        product.setName(request.getName());
        product.setTitle(request.getTitle());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setStatus(request.getStatus());
        productMapper.insert(product);
        return product.getId();
    }

    @Override
    public List<ProductListItemVO> listProducts() {
        return productMapper.selectList(new LambdaQueryWrapper<Product>()
                        .orderByDesc(Product::getId))
                .stream()
                .map(this::toListItem)
                .toList();
    }

    @Override
    public ProductDetailVO getProductDetail(Long id) {
        String cacheKey = RedisKeys.productDetail(id);
        ProductDetailVO cachedDetail = redisCacheService.get(cacheKey, ProductDetailVO.class).orElse(null);
        if (cachedDetail != null) {
            return cachedDetail;
        }

        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException("商品不存在");
        }
        ProductDetailVO detail = toDetail(product);
        redisCacheService.set(cacheKey, detail, PRODUCT_DETAIL_CACHE_TTL);
        return detail;
    }

    private ProductListItemVO toListItem(Product product) {
        ProductListItemVO item = new ProductListItemVO();
        item.setId(product.getId());
        item.setName(product.getName());
        item.setTitle(product.getTitle());
        item.setPrice(product.getPrice());
        item.setStock(product.getStock());
        item.setStatus(product.getStatus());
        return item;
    }

    private ProductDetailVO toDetail(Product product) {
        ProductDetailVO detail = new ProductDetailVO();
        detail.setId(product.getId());
        detail.setName(product.getName());
        detail.setTitle(product.getTitle());
        detail.setPrice(product.getPrice());
        detail.setStock(product.getStock());
        detail.setStatus(product.getStatus());
        detail.setCreateTime(product.getCreateTime());
        detail.setUpdateTime(product.getUpdateTime());
        return detail;
    }
}
