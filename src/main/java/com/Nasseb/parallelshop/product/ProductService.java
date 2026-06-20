package com.Nasseb.parallelshop.product;

import com.Nasseb.parallelshop.utils.PerformanceLogger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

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

    /*
     * BEFORE FIX for Transaction Integrity:
     * This method does NOT use @Transactional.
     * If payment fails after stock update, the stock may remain changed.
     */
    public Product checkoutUnsafe(Long productId, PaymentRequest request) {
        long start = PerformanceLogger.startTime();
        long memory = PerformanceLogger.usedMemory();

        Product product = productRepo.findById(productId).orElseThrow();

        System.out.println("[UNSAFE CHECKOUT] Read stock = " + product.getStock());

        if (product.getStock() <= 0) {
            throw new RuntimeException("Out of stock");
        }

        product.setStock(product.getStock() - 1);
        Product savedProduct = productRepo.saveAndFlush(product);

        System.out.println("[UNSAFE CHECKOUT] Stock updated to = " + savedProduct.getStock());

        simulatePayment(savedProduct, request);

        PurchaseOrder order = orderRepo.save(new PurchaseOrder(savedProduct, 1));
        invoiceQueueService.enqueueInvoice(order.getId());

        PerformanceLogger.log("BEFORE FIX - CHECKOUT WITHOUT TRANSACTION", start, memory);

        return savedProduct;
    }

    /*
     * AFTER FIX for Locking + ACID:
     * @Transactional makes all operations one atomic unit.
     * PESSIMISTIC_WRITE locks the product row in DB.
     * If payment fails, Spring rolls back stock update and order creation.
     */
    @Transactional
    public Product checkoutSafe(Long productId, PaymentRequest request) {
        long start = PerformanceLogger.startTime();
        long memory = PerformanceLogger.usedMemory();

        Product product = productRepo.findByIdForUpdate(productId).orElseThrow();

        System.out.println("[SAFE CHECKOUT] Product row locked by "
                + Thread.currentThread().getName());

        System.out.println("[SAFE CHECKOUT] Read stock = " + product.getStock());

        if (product.getStock() <= 0) {
            throw new RuntimeException("Out of stock");
        }

        product.setStock(product.getStock() - 1);

        Product savedProduct = productRepo.saveAndFlush(product);

        System.out.println("[SAFE CHECKOUT] Stock updated to = " + savedProduct.getStock());

        simulatePayment(savedProduct, request);

        PurchaseOrder order = orderRepo.save(new PurchaseOrder(savedProduct, 1));

        /*
         * Important:
         * The order is created inside the transaction.
         * If payment fails before this line, stock rollback happens.
         */
        invoiceQueueService.enqueueInvoice(order.getId());

        PerformanceLogger.log("AFTER FIX - ACID CHECKOUT WITH DB LOCK", start, memory);

        return savedProduct;
    }

    private void simulatePayment(Product product, PaymentRequest request) {
        BigDecimal requiredAmount = product.getPrice();

        System.out.println("[PAYMENT] Required amount = " + requiredAmount);
        System.out.println("[PAYMENT] Paid amount = " + request.getPaidAmount());

        sleep(1000);

        if (request.isSimulatePaymentFailure()) {
            System.out.println("[PAYMENT] Simulated payment failure");
            throw new RuntimeException("Payment failed intentionally");
        }

        if (request.getPaidAmount() == null ||
                request.getPaidAmount().compareTo(requiredAmount) < 0) {
            System.out.println("[PAYMENT] Not enough money");
            throw new RuntimeException("Payment amount is not enough");
        }

        System.out.println("[PAYMENT] Payment completed successfully");
    }
    @Transactional
    public Product stressBuySafe(Long productId) {
        Product product = productRepo.findByIdForUpdate(productId).orElseThrow();

        System.out.println("[STRESS SAFE BUY] Locked product "
                + productId
                + " by "
                + Thread.currentThread().getName()
                + ", stock = "
                + product.getStock());

        if (product.getStock() <= 0) {
            throw new RuntimeException("Out of stock");
        }

        product.setStock(product.getStock() - 1);

        return productRepo.saveAndFlush(product);
    }

    private void sleep(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}