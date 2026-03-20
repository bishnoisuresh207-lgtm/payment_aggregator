package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.suresh.payment_aggregator.enums.ReconBatchStatus;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SettlementDecisionDTO {
    private Long batchId;
    private String batchRef;
    private String nodalRef;
    private Long records;
    private BigDecimal batchAmount;
    private BigDecimal nodalAmount;
    private ReconBatchStatus Status;
    private LocalDate settlementDate;
}
