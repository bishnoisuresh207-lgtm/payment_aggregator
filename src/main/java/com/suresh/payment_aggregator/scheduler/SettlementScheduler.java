package com.suresh.payment_aggregator.scheduler;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.suresh.payment_aggregator.service.SettlementService;

@Component
public class SettlementScheduler {
    @Autowired
    private SettlementService settlementService;

   @Scheduled(cron = "0 0 * * * *")
    public void runMerchantSettlement() {
        settlementService.updateMerchantBalanceFromLedger();
    }

    @Scheduled(cron = "0 0 0 * * *")
    public void payoutMerchant() {
        settlementService.processMerchantPayout();
    }
}
