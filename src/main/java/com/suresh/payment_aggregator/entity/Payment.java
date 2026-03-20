package com.suresh.payment_aggregator.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.suresh.payment_aggregator.enums.PaymentMode;
import com.suresh.payment_aggregator.enums.PaymentReconStatus;
import com.suresh.payment_aggregator.enums.PaymentStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "payments")
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;
    @ManyToOne
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;
    
    @Column(nullable = false)
    private BigDecimal grossAmount; 

    @Column(nullable = false)
    private BigDecimal platformFee; 

    @Column(nullable = false)
    private BigDecimal netAmount; 

    @Column(nullable = false)
    private BigDecimal gstAmount;

    @Column(nullable = false)
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    @Column(unique = true)
    private String providerReference;
    @Column(unique = true)
    private String gatewayOrderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMode paymentMode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentReconStatus reconStatus;

    private Boolean settled = false;

    private String failureReason;
    @Column(nullable = false)
    private int retryCount = 0;

    private LocalDateTime reconciledAt;
    private LocalDateTime settledAt;
    private LocalDateTime capturedAt;
    @CreationTimestamp
    private LocalDateTime createdAt;

}
