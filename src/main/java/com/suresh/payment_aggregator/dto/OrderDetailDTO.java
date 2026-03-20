package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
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
public class OrderDetailDTO {

    // Order
    private Long orderId;
    private String orderRef;
    private String orderToken;
    private BigDecimal amount;
    private OrderStatus orderStatus;
    private LocalDateTime orderCreatedAt;

    // Merchant
    private String merchantName;

    // Customer
    private String customerName;
    private String customerEmail;
    private String customerMobile;

    // Payment
    private Long paymentId;
    private PaymentMode paymentMode;
    private PaymentStatus paymentStatus;
    private String providerReference;
    private String gatewayOrderId;
    private String failureReason;
    private int retryCount;
    private LocalDateTime capturedAt;

    // Reconciliation
    private Long reconId;
    private BigDecimal systemAmount;
    private BigDecimal reconAmount;
    private BigDecimal difference;
    private ReconciliationStatus reconStatus;
    private SettlementState settlementState;
    private LocalDate settlementDate;

    // Batch
    private String batchRef;
    private ReconBatchStatus batchStatus;
}
