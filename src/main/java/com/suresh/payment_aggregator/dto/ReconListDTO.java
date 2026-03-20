package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.suresh.payment_aggregator.enums.ReconciliationStatus;
import com.suresh.payment_aggregator.enums.SettlementState;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReconListDTO {
    private Long reconId;
    private String orderRef;
    private String merchantName;
    private String txnId;
    private BigDecimal systemAmount;
    private BigDecimal reconAmount;
    private ReconciliationStatus status;
    private SettlementState settlementState;
    private LocalDateTime createdAt;
}
 