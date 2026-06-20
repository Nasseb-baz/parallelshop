package com.Nasseb.parallelshop.product;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ProductCacheService {

    private final Map<Long, Product> productCache = new ConcurrentHashMap<>();

    public Product get(Long id) {
        return productCache.get(id);
    }

    public void put(Long id, Product product) {
        productCache.put(id, product);
    }

    public void evict(Long id) {
        productCache.remove(id);
    }

    public int size() {
        return productCache.size();
    }

    public void clear() {
        productCache.clear();
    }
}