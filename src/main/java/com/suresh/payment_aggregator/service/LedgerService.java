package com.suresh.payment_aggregator.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.suresh.payment_aggregator.entity.Ledger;
import com.suresh.payment_aggregator.repository.LedgerRepository;

@Service
public class LedgerService {
    @Autowired
    private LedgerRepository ledgerRepository;

    public String getLedgerRef() {
        Ledger ledger = ledgerRepository.findTopByOrderByCreatedAtDesc().orElse(null);
        if (ledger == null) {
            return "LR-00000001";
        }
        String lastRef = ledger.getLedgerRef();
        String numberPart = lastRef.substring(4);
        long nextNumber = Long.parseLong(numberPart) + 1;
        return String.format("LR-%08d", nextNumber);
    }
}
