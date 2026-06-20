package com.Nasseb.parallelshop.product;

import com.Nasseb.parallelshop.utils.PerformanceLogger;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/api/stress")
public class StressTestController {

    private final ProductRepository productRepo;

    public StressTestController(ProductRepository productRepo) {
        this.productRepo = productRepo;
    }

    /*
     * Requirement 9:
     * Stress test with 100 concurrent users.
     *
     * Example:
     * GET /api/stress/checkout-safe/15?users=100
     */
    @GetMapping("/checkout-safe/{productId}")
    public String stressCheckoutSafe(@PathVariable Long productId,
                                     @RequestParam(defaultValue = "100") int users)
            throws InterruptedException {

        long globalStart = PerformanceLogger.startTime();
        long globalMemory = PerformanceLogger.usedMemory();

        String url = "http://localhost:8081/api/products/stress-buy-safe/" + productId;

        HttpClient client = HttpClient.newHttpClient();

        CountDownLatch ready = new CountDownLatch(users);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(users);

        AtomicInteger success = new AtomicInteger(0);
        AtomicInteger failed = new AtomicInteger(0);
        AtomicLong totalResponseTimeMs = new AtomicLong(0);

        StringBuilder sampleLogs = new StringBuilder();

        for (int i = 1; i <= users; i++) {
            int userNumber = i;

            new Thread(() -> {
                try {
                    ready.countDown();
                    start.await();

                    long requestStart = System.nanoTime();

                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create(url))
                            .POST(HttpRequest.BodyPublishers.noBody())
                            .build();

                    HttpResponse<String> response = client.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

                    long requestEnd = System.nanoTime();
                    long responseMs = (requestEnd - requestStart) / 1_000_000;

                    totalResponseTimeMs.addAndGet(responseMs);

                    if (response.statusCode() >= 200 && response.statusCode() < 300) {
                        success.incrementAndGet();
                    } else {
                        failed.incrementAndGet();
                    }

                    synchronized (sampleLogs) {
                        if (userNumber <= 10) {
                            sampleLogs.append("User ")
                                    .append(userNumber)
                                    .append(" -> status ")
                                    .append(response.statusCode())
                                    .append(", time ")
                                    .append(responseMs)
                                    .append(" ms\n");
                        }
                    }

                } catch (Exception e) {
                    failed.incrementAndGet();

                    synchronized (sampleLogs) {
                        if (userNumber <= 10) {
                            sampleLogs.append("User ")
                                    .append(userNumber)
                                    .append(" -> ERROR ")
                                    .append(e.getClass().getSimpleName())
                                    .append("\n");
                        }
                    }
                } finally {
                    done.countDown();
                }
            }).start();
        }

        ready.await();

        long testStartMs = System.currentTimeMillis();

        System.out.println("[STRESS TEST] Starting " + users + " concurrent users...");
        start.countDown();

        done.await();

        long testEndMs = System.currentTimeMillis();
        long totalTestTimeMs = testEndMs - testStartMs;

        Product product = productRepo.findById(productId).orElseThrow();

        double avgResponseTime =
                users == 0 ? 0 : totalResponseTimeMs.get() / (double) users;

        String integrityStatus;

        if (product.getStock() < 0) {
            integrityStatus = "FAILED: stock is negative, data integrity lost.";
        } else {
            integrityStatus = "PASSED: stock is not negative, no data loss detected.";
        }

        String performanceReport = PerformanceLogger.log(
                "REQUIREMENT 9 - STRESS TEST 100 USERS",
                globalStart,
                globalMemory
        );

        return """
                ========== STRESS TEST REPORT ==========
                Target endpoint: %s
                Concurrent users: %d
                Successful requests: %d
                Failed requests: %d
                Total test time: %d ms
                Average response time: %.2f ms
                Final product stock: %d
                Data integrity status: %s
                
                Sample request logs:
                %s
                %s
                ========================================
                """.formatted(
                url,
                users,
                success.get(),
                failed.get(),
                totalTestTimeMs,
                avgResponseTime,
                product.getStock(),
                integrityStatus,
                sampleLogs,
                performanceReport
        );
    }
}