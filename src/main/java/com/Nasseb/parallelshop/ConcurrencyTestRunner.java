package com.Nasseb.parallelshop;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CountDownLatch;

public class ConcurrencyTestRunner {

    public static void main(String[] args) throws InterruptedException {
        String url = "http://localhost:8081/api/products/buy-safe/27";
        int totalRequests = 10;

        HttpClient client = HttpClient.newHttpClient();
        CountDownLatch ready = new CountDownLatch(totalRequests);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(totalRequests);

        for (int i = 0; i < totalRequests; i++) {
            final int requestNumber = i + 1;

            new Thread(() -> {
                try {
                    ready.countDown();
                    start.await();

                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create(url))
                            .POST(HttpRequest.BodyPublishers.noBody())
                            .build();

                    HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                    System.out.println("Request " + requestNumber +
                            " -> Status: " + response.statusCode() +
                            " -> Body: " + response.body());

                } catch (Exception e) {
                    System.out.println("Request " + requestNumber + " -> ERROR: " + e.getClass().getName());
                    e.printStackTrace();
                } finally {
                    done.countDown();
                }
            }).start();
        }

        ready.await();
        System.out.println("All threads are ready...");
        System.out.println("Sending all requests at the same time...");
        start.countDown();
        done.await();

        System.out.println("Finished.");
    }
}