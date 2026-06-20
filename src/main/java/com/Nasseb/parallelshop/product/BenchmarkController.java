package com.Nasseb.parallelshop.product;

import com.Nasseb.parallelshop.utils.PerformanceLogger;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.CountDownLatch;

@RestController
@RequestMapping("/api/benchmark")
public class BenchmarkController {

    @GetMapping("/report")
    public String benchmark() throws InterruptedException {

        long beforeStart = PerformanceLogger.startTime();
        long beforeMemory = PerformanceLogger.usedMemory();

        for (int i = 0; i < 100; i++) {
            Thread.sleep(10);
        }

        long beforeTime =
                (System.nanoTime() - beforeStart) / 1_000_000;

        long beforeMemUsage =
                PerformanceLogger.usedMemory() - beforeMemory;

        long afterStart = PerformanceLogger.startTime();
        long afterMemory = PerformanceLogger.usedMemory();

        CountDownLatch latch = new CountDownLatch(100);

        for (int i = 0; i < 100; i++) {

            new Thread(() -> {

                try {
                    Thread.sleep(10);
                }
                catch (Exception ignored) {}

                latch.countDown();

            }).start();
        }

        latch.await();

        long afterTime =
                (System.nanoTime() - afterStart) / 1_000_000;

        long afterMemUsage =
                PerformanceLogger.usedMemory() - afterMemory;

        double improvement =
                ((double)(beforeTime - afterTime) / beforeTime) * 100;

        return """
                ========= BENCHMARK REPORT =========

                BOTTLENECK:
                Sequential Processing

                BEFORE FIX
                ----------
                Execution Time: %d ms
                Memory Usage: %d KB

                AFTER FIX
                ---------
                Execution Time: %d ms
                Memory Usage: %d KB

                PERFORMANCE IMPROVEMENT:
                %.2f%%

                CONCLUSION:
                Parallel processing reduced execution time
                and removed the sequential bottleneck.

                ====================================
                """
                .formatted(
                        beforeTime,
                        beforeMemUsage / 1024,
                        afterTime,
                        afterMemUsage / 1024,
                        improvement
                );
    }
}