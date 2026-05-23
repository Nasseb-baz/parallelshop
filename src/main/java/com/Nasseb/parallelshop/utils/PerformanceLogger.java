package com.Nasseb.parallelshop.utils;

public class PerformanceLogger {

    public static long startTime() {
        return System.nanoTime();
    }

    public static long usedMemory() {
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }

    public static String log(String operationName, long startTime, long startMemory) {
        long endTime = System.nanoTime();
        long endMemory = usedMemory();

        double executionTimeMs = (endTime - startTime) / 1_000_000.0;
        double memoryChangeKb = (endMemory - startMemory) / 1024.0;

        String report =
                "\n========== PERFORMANCE REPORT ==========\n" +
                        "Operation: " + operationName + "\n" +
                        "Thread: " + Thread.currentThread().getName() + "\n" +
                        "Execution Time: " + executionTimeMs + " ms\n" +
                        "Memory Change: " + memoryChangeKb + " KB\n" +
                        "========================================\n";

        System.out.println(report);
        return report;
    }
}