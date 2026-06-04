package com.ecommerce.orderprocessing.scheduler;

import com.ecommerce.orderprocessing.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderProcessingScheduler {

    private final OrderService orderService;

    @Scheduled(fixedRateString = "${orders.processing-job.fixed-rate-ms:300000}")
    public void processPendingOrders() {
        int updatedOrders = orderService.processPendingOrders();
        log.info("Moved {} PENDING orders to PROCESSING", updatedOrders);
    }
}
