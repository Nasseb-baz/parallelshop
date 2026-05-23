package com.Nasseb.parallelshop.product;

import com.Nasseb.parallelshop.utils.PerformanceLogger;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.Semaphore;

@RestController
@RequestMapping("/api/capacity")
public class CapacityController {

    private final Semaphore semaphore = new Semaphore(3);

    @PostMapping("/heavy-task-unsafe")
    public ResponseEntity<String> heavyTaskUnsafe() {
        long start = PerformanceLogger.startTime();
        long memory = PerformanceLogger.usedMemory();

        System.out.println("[UNSAFE CAPACITY] Request accepted by "
                + Thread.currentThread().getName());

        sleep(5000);

        String report = PerformanceLogger.log(
                "BEFORE FIX - UNSAFE HEAVY TASK WITHOUT LIMIT",
                start,
                memory
        );

        return ResponseEntity.ok(
                "Unsafe heavy task completed.\n" + report
        );
    }


    @PostMapping("/heavy-task")
    public ResponseEntity<String> heavyTaskSafe() {
        long start = PerformanceLogger.startTime();
        long memory = PerformanceLogger.usedMemory();

        if (!semaphore.tryAcquire()) {
            String report = PerformanceLogger.log(
                    "AFTER FIX - HEAVY TASK REJECTED BY SEMAPHORE",
                    start,
                    memory
            );

            return ResponseEntity
                    .status(429)
                    .body("Server is busy. Too many concurrent operations.\n" + report);
        }

        try {
            System.out.println("[SAFE CAPACITY] Request accepted by "
                    + Thread.currentThread().getName());

            sleep(5000);

            String report = PerformanceLogger.log(
                    "AFTER FIX - SAFE HEAVY TASK WITH SEMAPHORE",
                    start,
                    memory
            );

            return ResponseEntity.ok(
                    "Safe heavy task completed successfully.\n" + report
            );

        } finally {
            semaphore.release();
            System.out.println("[SAFE CAPACITY] Resource released by "
                    + Thread.currentThread().getName());
        }
    }

    private void sleep(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}