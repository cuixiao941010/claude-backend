package com.claude.biz.controller;

import com.claude.biz.entity.Product;
import com.claude.common.feign.ConfigFeignClient;
import com.claude.biz.repository.ProductRepository;
import com.claude.common.result.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/product")
@RequiredArgsConstructor
public class ProductController {

    private final ProductRepository productRepository;
    private final ConfigFeignClient configFeignClient;

    @GetMapping
    public Result<List<Product>> list() {
        return Result.success(productRepository.findAll());
    }

    @GetMapping("/{id}")
    public Result<Product> getById(@PathVariable Long id) {
        return Result.success(productRepository.findById(id).orElse(null));
    }

    @PostMapping
    public Result<Product> create(@RequestBody Product product) {
        return Result.success(productRepository.save(product));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        productRepository.deleteById(id);
        return Result.success();
    }

    @GetMapping("/dict-demo")
    public Result<Map<String, Object>> dictDemo() {
        Map<String, Object> dictData = configFeignClient.getDictData("product_category");
        return Result.success(dictData);
    }
}
