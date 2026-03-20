package com.suresh.payment_aggregator.scheduler;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.suresh.payment_aggregator.service.RefundService;

@Component
public class RefundScheduler {
    @Autowired
    private RefundService refundService;

    @Scheduled(cron = "0 0 9,14,20 * * *")
    public void pendingRefund() {
        refundService.pendingRefund();
    }
}
