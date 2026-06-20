package com.Nasseb.parallelshop.product;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalTime;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
public class NodeController {

    @Value("${server.port}")
    private String serverPort;

    private final AtomicInteger handledRequests = new AtomicInteger(0);

    @GetMapping("/api/node/process")
    public String processRequestOnNode() throws InterruptedException {
        int requestNumber = handledRequests.incrementAndGet();

        String log = "[NODE " + serverPort + "] handled request #"
                + requestNumber
                + " at " + LocalTime.now()
                + " on thread " + Thread.currentThread().getName();

        System.out.println(log);

        Thread.sleep(500);

        return "Handled by node on port " + serverPort
                + "\nNode local handled requests = " + requestNumber
                + "\nThread: " + Thread.currentThread().getName();
    }
}