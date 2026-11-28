package com.dakart.ecommerce.controller;

import com.dakart.ecommerce.entity.Product;
import com.dakart.ecommerce.entity.Variation;
import com.dakart.ecommerce.repository.ProductRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class RestApiController {

    private final ProductRepository productRepository;

    public RestApiController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping("/search/suggest")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> searchSuggest(@RequestParam(defaultValue = "") String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return List.of();
        }
        return productRepository.searchProducts(keyword.trim(), PageRequest.of(0, 6))
                .getContent()
                .stream()
                .map(p -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("id", p.getId());
                    item.put("name", p.getProductName());
                    item.put("price", p.getPrice());
                    item.put("image", p.getImageUrl());
                    item.put("url", p.getUrl());
                    item.put("category", p.getCategory().getCategoryName());
                    return item;
                })
                .toList();
    }

    @GetMapping("/products/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> quickViewProduct(@PathVariable Long id) {
        return productRepository.findById(id).map(p -> {
            Map<String, Object> data = new HashMap<>();
            data.put("id", p.getId());
            data.put("name", p.getProductName());
            data.put("price", p.getPrice());
            data.put("stock", p.getStock());
            data.put("description", p.getDescription());
            data.put("image", p.getImageUrl());
            data.put("url", p.getUrl());
            data.put("category", p.getCategory().getCategoryName());
            data.put("avgRating", p.averageReview());
            data.put("reviewCount", p.countReview());
            data.put("colors", p.getColorVariations().stream().map(Variation::getVariationValue).toList());
            data.put("sizes", p.getSizeVariations().stream().map(Variation::getVariationValue).toList());
            return ResponseEntity.ok(data);
        }).orElse(ResponseEntity.notFound().build());
    }
}
