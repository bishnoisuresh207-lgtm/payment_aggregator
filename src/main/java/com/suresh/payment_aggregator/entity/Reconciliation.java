package com.suresh.payment_aggregator.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.suresh.payment_aggregator.enums.ReconciliationStatus;
import com.suresh.payment_aggregator.enums.SettlementState;
import com.suresh.payment_aggregator.enums.TxnType;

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
@Table(name = "reconciliations")
public class Reconciliation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long reconId;

    @ManyToOne
    @JoinColumn(name = "payment_id")
    private Payment payment;

    @ManyToOne
    @JoinColumn(name = "refund_id")
    private Refund refund;

    @ManyToOne
    @JoinColumn(name = "recon_batch_id")
    private ReconciliationBatch reconBatch;

    @ManyToOne
    @JoinColumn(name = "merchant_id")
    private Merchant merchant;
    
    private String orderRef;

    @Column(name = "txn_id", nullable = false, length = 64)
    private String txnId;

    @Column(name = "system_amount", precision = 15, scale = 2)
    private BigDecimal systemAmount;

    @Column(name = "recon_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal reconAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReconciliationStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SettlementState settlementState;

    @Enumerated(EnumType.STRING)
    private TxnType txnType;

    @Column(length = 255)
    private String remarks;

    @Column(name = "settlement_date", nullable = false)
    private LocalDate settlementDate;
    @CreationTimestamp
    private LocalDateTime createAt;

}
