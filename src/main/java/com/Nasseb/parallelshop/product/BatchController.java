package com.Nasseb.parallelshop.product;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/batch")
public class BatchController {

    private final DailySalesBatchService batchService;

    public BatchController(DailySalesBatchService batchService) {
        this.batchService = batchService;
    }


    @GetMapping("/all-at-once")
    public String processAllOrdersAtOnce() {
        return batchService.processAllOrdersAtOnce();
    }


    @GetMapping("/daily-sales")
    public String processTodaySalesInChunks() {
        return batchService.processTodaySalesInChunks();
    }
}