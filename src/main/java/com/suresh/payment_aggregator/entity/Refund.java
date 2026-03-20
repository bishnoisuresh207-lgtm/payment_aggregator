package com.suresh.payment_aggregator.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.suresh.payment_aggregator.enums.RefundStatus;
import com.suresh.payment_aggregator.enums.RefundTiming;
import com.suresh.payment_aggregator.enums.RefundType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class Refund {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long refundId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id")
    private Payment payment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    @ManyToOne
    @JoinColumn(name = "merchant_id")
    private Merchant merchant;

    @Column(nullable = false, length = 100)
    private String paymentTxnId;

    @Column(unique = true, length = 100)
    private String refundTxnId;

    @Column(nullable = false, unique = true, length = 100)
    private String refundReference;

    private BigDecimal refundAmount;
    private BigDecimal feeReversedAmount = BigDecimal.ZERO;
    private BigDecimal merchantDeductionAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RefundType refundType;
    
    @Enumerated(EnumType.STRING)
    private RefundTiming refundTiming;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RefundStatus status;

    @Column(name = "merchant_ref", length = 100)
    private String merchantRef;

    private String reason;
    @Column(nullable = false)
    private Boolean isSettle;

    @CreationTimestamp
    private LocalDateTime createdAt;

    private LocalDateTime initiatedAt;
    private LocalDateTime processedAt;
}
