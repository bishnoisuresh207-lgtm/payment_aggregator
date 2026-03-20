package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.suresh.payment_aggregator.enums.RefundStatus;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RefundResponseDTO {
    private String refundRef;
    private String orderRef;
    private BigDecimal refundAmount;
    private RefundStatus status;
    private BigDecimal totalRefundedAmount;
    private BigDecimal remainingRefundableAmount;
    private String message;
    private LocalDateTime createdAt;
}
