package com.Nasseb.parallelshop.product;

import com.Nasseb.parallelshop.utils.PerformanceLogger;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

@Service
public class InvoiceQueueService {

    private final BlockingQueue<Long> invoiceQueue = new LinkedBlockingQueue<>();

    public void enqueueInvoice(Long orderId) {
        invoiceQueue.add(orderId);
        System.out.println("[QUEUE] Invoice task added for order id = " + orderId);
    }

    @PostConstruct
    public void startWorker() {
        Thread worker = new Thread(() -> {
            while (true) {
                try {
                    Long orderId = invoiceQueue.take();

                    long start = PerformanceLogger.startTime();
                    long memory = PerformanceLogger.usedMemory();

                    System.out.println("[QUEUE] Processing invoice for order id = " + orderId);

                    Thread.sleep(4000);

                    System.out.println("[QUEUE] Invoice generated for order id = " + orderId);

                    PerformanceLogger.log("ASYNC INVOICE QUEUE WORKER", start, memory);

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });

        worker.setName("invoice-worker-thread");
        worker.setDaemon(true);
        worker.start();
    }
}