package com.Nasseb.parallelshop.product;

import com.Nasseb.parallelshop.utils.PerformanceLogger;
import org.springframework.stereotype.Service;

@Service
public class ProductService {

    private final ProductRepository productRepo;
    private final PurchaseOrderRepository orderRepo;
    private final InvoiceQueueService invoiceQueueService;

    public ProductService(ProductRepository productRepo,
                          PurchaseOrderRepository orderRepo,
                          InvoiceQueueService invoiceQueueService) {
        this.productRepo = productRepo;
        this.orderRepo = orderRepo;
        this.invoiceQueueService = invoiceQueueService;
    }

    /*
     * BEFORE FIX for Concurrent Access
     * This method has no synchronization.
     * Multiple threads can read the same stock value at the same time.
     */
    public Product buyUnsafe(Long productId) {
        long start = PerformanceLogger.startTime();
        long memory = PerformanceLogger.usedMemory();

        Product product = productRepo.findById(productId).orElseThrow();

        System.out.println("[UNSAFE BUY] " + Thread.currentThread().getName()
                + " read stock = " + product.getStock());

        if (product.getStock() <= 0) {
            throw new RuntimeException("Out of stock");
        }

        sleep(2000);

        product.setStock(product.getStock() - 1);

        System.out.println("[UNSAFE BUY] " + Thread.currentThread().getName()
                + " writing stock = " + product.getStock());

        Product savedProduct = productRepo.saveAndFlush(product);

        PurchaseOrder order = orderRepo.save(new PurchaseOrder(savedProduct, 1));
        invoiceQueueService.enqueueInvoice(order.getId());

        PerformanceLogger.log("BEFORE FIX - UNSAFE BUY", start, memory);

        return savedProduct;
    }


    public synchronized Product buySafe(Long productId) {
        long start = PerformanceLogger.startTime();
        long memory = PerformanceLogger.usedMemory();

        Product product = productRepo.findById(productId).orElseThrow();

        System.out.println("[SAFE BUY] " + Thread.currentThread().getName()
                + " read stock = " + product.getStock());

        if (product.getStock() <= 0) {
            throw new RuntimeException("Out of stock");
        }

        sleep(2000);

        product.setStock(product.getStock() - 1);

        System.out.println("[SAFE BUY] " + Thread.currentThread().getName()
                + " writing stock = " + product.getStock());

        Product savedProduct = productRepo.saveAndFlush(product);

        PurchaseOrder order = orderRepo.save(new PurchaseOrder(savedProduct, 1));




        invoiceQueueService.enqueueInvoice(order.getId());

        PerformanceLogger.log("AFTER FIX - SAFE BUY + ASYNC QUEUE", start, memory);

        return savedProduct;
    }

    /*
     * BEFORE FIX for Async Queue
     * The user waits until invoice generation finishes.
     * This makes the request slower and keeps the request thread busy.
     */
    public synchronized Product buySync(Long productId) {
        long start = PerformanceLogger.startTime();
        long memory = PerformanceLogger.usedMemory();

        Product product = productRepo.findById(productId).orElseThrow();

        System.out.println("[SYNC BUY] " + Thread.currentThread().getName()
                + " read stock = " + product.getStock());

        if (product.getStock() <= 0) {
            throw new RuntimeException("Out of stock");
        }

        sleep(2000);

        product.setStock(product.getStock() - 1);

        System.out.println("[SYNC BUY] " + Thread.currentThread().getName()
                + " writing stock = " + product.getStock());

        Product savedProduct = productRepo.saveAndFlush(product);

        PurchaseOrder order = orderRepo.save(new PurchaseOrder(savedProduct, 1));

        System.out.println("[SYNC INVOICE] Generating invoice inside the same request for order id = "
                + order.getId());


        sleep(4000);

        System.out.println("[SYNC INVOICE] Invoice generated inside the request for order id = "
                + order.getId());

        PerformanceLogger.log("BEFORE FIX - SYNC BUY WITH INVOICE", start, memory);

        return savedProduct;
    }

    private void sleep(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}