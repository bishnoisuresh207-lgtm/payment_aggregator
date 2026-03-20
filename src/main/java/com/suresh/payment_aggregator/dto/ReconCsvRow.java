package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReconCsvRow {
    private String txnId;
    private String orderId;
    private BigDecimal amount;
    private String status;
    // private String paymentMenthod;
    private String txnDate;
    private String txnType;
}
