package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.suresh.payment_aggregator.enums.OrderStatus;
import com.suresh.payment_aggregator.enums.PaymentMode;
import com.suresh.payment_aggregator.enums.PaymentStatus;
import com.suresh.payment_aggregator.enums.ReconBatchStatus;
import com.suresh.payment_aggregator.enums.ReconciliationStatus;
import com.suresh.payment_aggregator.enums.SettlementState;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentDetailDTO {
    // Payment
    private Long paymentId;
    private BigDecimal amount;
    private PaymentMode paymentMode;
    private PaymentStatus paymentStatus;
    private String providerReference;
    private String gatewayOrderId;
    private int retryCount;
    private String failureReason;
    private LocalDateTime createdAt;
    private LocalDateTime capturedAt;

    // Order
    private Long orderId;
    private String orderRef;
    private OrderStatus orderStatus;

    // Merchant
    private String merchantName;

    // Recon
    private Long reconId;
    private BigDecimal systemAmount;
    private BigDecimal reconAmount;
    private BigDecimal difference;
    private ReconciliationStatus reconStatus;
    private SettlementState settlementState;
    private LocalDateTime reconciledAt;
    private LocalDateTime settledAt;

    // Batch
    private String batchRef;
    private ReconBatchStatus batchStatus;
}
