package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.suresh.payment_aggregator.enums.ReconBatchStatus;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BatchListDTO {
    private Long batchId;
    private String batchRef;
    private String channelName;
    private Long totalRecords;
    private Long matchedCount;
    private Long mismatchCount;
    private BigDecimal totalAmount;
    private BigDecimal matchAmount;
    private ReconBatchStatus batchStatus;
    private LocalDate settlementDate;

}
