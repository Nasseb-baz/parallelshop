package com.Nasseb.parallelshop.product;

import com.Nasseb.parallelshop.utils.PerformanceLogger;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductRepository productRepo;
    private final ProductService productService;
    private final ProductCacheService productCacheService;

    public ProductController(ProductRepository productRepo,
                             ProductService productService,
                             ProductCacheService productCacheService) {
        this.productRepo = productRepo;
        this.productService = productService;
        this.productCacheService = productCacheService;
    }

    @PostMapping
    public Product create(@RequestBody Product product) {
        Product saved = productRepo.save(product);
        productCacheService.evict(saved.getId());
        return saved;
    }

    /*
     * Default get.
     */
    @GetMapping("/{id}")
    public Product get(@PathVariable Long id) {
        return productRepo.findById(id).orElseThrow();
    }

    /*
     * BEFORE FIX for caching:
     * Always hits the database.
     */
    @GetMapping("/db/{id}")
    public Product getFromDatabaseAlways(@PathVariable Long id) {
        long start = PerformanceLogger.startTime();
        long memory = PerformanceLogger.usedMemory();

        System.out.println("[CACHE BEFORE] Always reading product from DATABASE, id = " + id);

        Product product = productRepo.findById(id).orElseThrow();

        PerformanceLogger.log("BEFORE FIX - PRODUCT READ FROM DATABASE", start, memory);

        return product;
    }

    /*
     * AFTER FIX for caching:
     * First request reads from DB, next requests read from cache.
     */
    @GetMapping("/cache/{id}")
    public Product getWithCache(@PathVariable Long id) {
        long start = PerformanceLogger.startTime();
        long memory = PerformanceLogger.usedMemory();

        Product cached = productCacheService.get(id);

        if (cached != null) {
            System.out.println("[CACHE HIT] Product id = " + id + " returned from cache");
            PerformanceLogger.log("AFTER FIX - CACHE HIT", start, memory);
            return cached;
        }

        System.out.println("[CACHE MISS] Product id = " + id + " not found in cache, reading from DB");

        Product product = productRepo.findById(id).orElseThrow();
        productCacheService.put(id, product);

        PerformanceLogger.log("AFTER FIX - CACHE MISS THEN DB READ", start, memory);

        return product;
    }

    @DeleteMapping("/cache")
    public String clearCache() {
        productCacheService.clear();
        return "Product cache cleared.";
    }

    @GetMapping("/cache-size")
    public String cacheSize() {
        return "Current cache size = " + productCacheService.size();
    }

    @PostMapping("/buy-unsafe/{id}")
    public Product buyUnsafe(@PathVariable Long id) {
        Product result = productService.buyUnsafe(id);
        productCacheService.evict(id);
        return result;
    }

    @PostMapping("/buy-safe/{id}")
    public Product buySafe(@PathVariable Long id) {
        Product result = productService.buySafe(id);
        productCacheService.evict(id);
        return result;
    }

    @PostMapping("/buy-sync/{id}")
    public Product buySync(@PathVariable Long id) {
        Product result = productService.buySync(id);
        productCacheService.evict(id);
        return result;
    }

    @PostMapping("/checkout-unsafe/{id}")
    public Product checkoutUnsafe(@PathVariable Long id,
                                  @RequestBody PaymentRequest request) {
        Product result = productService.checkoutUnsafe(id, request);
        productCacheService.evict(id);
        return result;
    }

    @PostMapping("/checkout-safe/{id}")
    public Product checkoutSafe(@PathVariable Long id,
                                @RequestBody PaymentRequest request) {
        Product result = productService.checkoutSafe(id, request);
        productCacheService.evict(id);
        return result;
    }
    @PostMapping("/stress-buy-safe/{id}")
    public Product stressBuySafe(@PathVariable Long id) {
        Product result = productService.stressBuySafe(id);
        productCacheService.evict(id);
        return result;
    }
}