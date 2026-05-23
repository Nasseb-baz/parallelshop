package com.Nasseb.parallelshop.product;
import com.Nasseb.parallelshop.utils.PerformanceLogger;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DailySalesBatchService {

    private final PurchaseOrderRepository orderRepo;

    public DailySalesBatchService(PurchaseOrderRepository orderRepo) {
        this.orderRepo = orderRepo;
    }


    @Scheduled(fixedRate = 60000)
    public void runAutomatically() {
        processTodaySalesInChunks();
    }


    public String processAllOrdersAtOnce() {
        long start = PerformanceLogger.startTime();
        long memory = PerformanceLogger.usedMemory();

        List<PurchaseOrder> orders = orderRepo.findAll();

        BigDecimal totalSales = BigDecimal.ZERO;

        for (PurchaseOrder order : orders) {
            totalSales = totalSales.add(order.getTotalPrice());
        }

        String report = PerformanceLogger.log(
                "BEFORE FIX - BATCH ALL ORDERS AT ONCE",
                start,
                memory
        );

        String result =
                "[UNSAFE BATCH RESULT] totalOrders = " + orders.size()
                        + ", totalSales = " + totalSales;

        System.out.println(result);

        return result + "\n" + report;
    }


    public String processTodaySalesInChunks() {
        long start = PerformanceLogger.startTime();
        long memory = PerformanceLogger.usedMemory();

        LocalDate today = LocalDate.now();

        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.plusDays(1).atStartOfDay();

        int page = 0;
        int chunkSize = 5;

        BigDecimal totalSales = BigDecimal.ZERO;
        long totalOrders = 0;

        Page<PurchaseOrder> orderPage;

        do {
            orderPage = orderRepo.findByCreatedAtBetween(
                    startOfDay,
                    endOfDay,
                    PageRequest.of(page, chunkSize)
            );

            System.out.println("[SAFE BATCH] Processing chunk number "
                    + page + " with size = " + orderPage.getContent().size());

            for (PurchaseOrder order : orderPage.getContent()) {
                totalSales = totalSales.add(order.getTotalPrice());
                totalOrders++;
            }

            page++;

        } while (orderPage.hasNext());

        String report = PerformanceLogger.log(
                "AFTER FIX - BATCH PROCESSING IN CHUNKS",
                start,
                memory
        );

        String result =
                "[SAFE BATCH RESULT] totalOrders = " + totalOrders
                        + ", totalSales = " + totalSales;

        System.out.println(result);

        return result + "\n" + report;
    }
}