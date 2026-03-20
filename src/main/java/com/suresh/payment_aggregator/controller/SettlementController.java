package com.suresh.payment_aggregator.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.suresh.payment_aggregator.repository.ReconciliationBatchRepository;
import com.suresh.payment_aggregator.service.SettlementService;

@Controller
public class SettlementController {
    @Autowired
    private ReconciliationBatchRepository batchRepository;
    @Autowired
    private SettlementService settlementService;

    @GetMapping("/admin/settlement/settle")
    public String settle(@RequestParam Long id) {
        return "redirect:/admin/settlement";
    }
}
