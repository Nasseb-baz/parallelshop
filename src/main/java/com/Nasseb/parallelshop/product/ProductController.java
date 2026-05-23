package com.Nasseb.parallelshop.product;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductRepository productRepo;
    private final ProductService productService;

    public ProductController(ProductRepository productRepo,
                             ProductService productService) {
        this.productRepo = productRepo;
        this.productService = productService;
    }

    @PostMapping
    public Product create(@RequestBody Product product) {
        return productRepo.save(product);
    }

    @GetMapping("/{id}")
    public Product get(@PathVariable Long id) {
        return productRepo.findById(id).orElseThrow();
    }

    /*
     * BEFORE FIX:
     * Race condition can happen here.
     */
    @PostMapping("/buy-unsafe/{id}")
    public Product buyUnsafe(@PathVariable Long id) {
        return productService.buyUnsafe(id);
    }

    /*
     * AFTER FIX:
     * synchronized access + async invoice queue.
     */
    @PostMapping("/buy-safe/{id}")
    public Product buySafe(@PathVariable Long id) {
        return productService.buySafe(id);
    }

    /*
     * BEFORE FIX for async queue:
     * invoice generation happens inside the request.
     */
    @PostMapping("/buy-sync/{id}")
    public Product buySync(@PathVariable Long id) {
        return productService.buySync(id);
    }
}