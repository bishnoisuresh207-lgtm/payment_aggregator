package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.suresh.payment_aggregator.enums.RefundStatus;
import com.suresh.payment_aggregator.enums.RefundType;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RefundListDTO {
    private Long refundId;
    private String refundReference;
    private String paymentTxnId;
    private String orderRef;
    private BigDecimal refundAmount;
    private RefundStatus status;
    private RefundType refundType;
    private LocalDateTime createdAt;
}