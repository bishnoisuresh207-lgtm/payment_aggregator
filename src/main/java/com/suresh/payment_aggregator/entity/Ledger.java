package com.suresh.payment_aggregator.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.suresh.payment_aggregator.enums.LedgerAccountType;
import com.suresh.payment_aggregator.enums.LedgerEntryType;
import com.suresh.payment_aggregator.enums.LedgerFundStatus;
import com.suresh.payment_aggregator.enums.LedgerReferenceType;
import com.suresh.payment_aggregator.enums.LedgerStatus;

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
@Table(name = "ledgers")
public class Ledger {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long ledgerId;

    @Column(nullable = false, unique = true, length = 50)
    private String ledgerRef;

    @ManyToOne
    @JoinColumn(name = "merchant_id")
    private Merchant merchant;
    
    @ManyToOne
    @JoinColumn(name = "payment_id")
    private Payment payment;

    @ManyToOne
    @JoinColumn(name = "recon_id")
    private Reconciliation reconciliation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LedgerAccountType accountType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private LedgerEntryType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LedgerReferenceType referenceType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LedgerFundStatus fundStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LedgerStatus status;

    private BigDecimal amount;
    private BigDecimal balanceAfter;

    private LocalDate transactionDate;
    @CreationTimestamp
    private LocalDateTime createdAt;

    private String remarks;

}
