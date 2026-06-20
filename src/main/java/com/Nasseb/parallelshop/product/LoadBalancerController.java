package com.Nasseb.parallelshop.product;

import com.Nasseb.parallelshop.utils.PerformanceLogger;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
public class LoadBalancerController {

    private final String[] nodes = {
            "http://localhost:8000/api/node/process",
            "http://localhost:8001/api/node/process",
            "http://localhost:8002/api/node/process"
    };

    private final AtomicInteger counter = new AtomicInteger(0);
    private final HttpClient client = HttpClient.newHttpClient();

    @GetMapping("/api/load/before")
    public String beforeLoadDistribution() throws Exception {
        long start = PerformanceLogger.startTime();
        long memory = PerformanceLogger.usedMemory();

        String selectedNode = nodes[0];

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(selectedNode))
                .GET()
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        String report = PerformanceLogger.log(
                "BEFORE FIX - ALL REQUESTS TO ONE NODE",
                start,
                memory
        );

        return "Before fix: all requests go to node 8000\n"
                + response.body()
                + "\n" + report;
    }

    @GetMapping("/api/load/after")
    public String afterLoadDistribution() throws Exception {
        long start = PerformanceLogger.startTime();
        long memory = PerformanceLogger.usedMemory();

        int index = Math.abs(counter.getAndIncrement() % nodes.length);
        String selectedNode = nodes[index];

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(selectedNode))
                .GET()
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        String report = PerformanceLogger.log(
                "AFTER FIX - ROUND ROBIN LOAD DISTRIBUTION",
                start,
                memory
        );

        return "After fix: Round Robin selected node index = " + index
                + "\n" + response.body()
                + "\nStrategy: Round Robin"
                + "\nReason: simple fair distribution when nodes are similar.\n"
                + report;
    }
}