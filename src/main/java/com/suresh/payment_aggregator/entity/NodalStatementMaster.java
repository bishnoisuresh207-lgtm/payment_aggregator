package com.suresh.payment_aggregator.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.suresh.payment_aggregator.enums.NodalStatementStatus;
import com.suresh.payment_aggregator.enums.SettlementState;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
public class NodalStatementMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne
    @JoinColumn(name = "channel_id")
    private Channel channel;
    @Column(name = "statement_ref", nullable = false, length = 50)
    private String statementRef;
    private String txnRefNumber;
    private BigDecimal amount;
    @Column(nullable = false)
    private BigDecimal settleAmount;
    private LocalDate nodalDate;
    private String description;

    @Enumerated(EnumType.STRING)
    private NodalStatementStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SettlementState settlementState;

    @CreationTimestamp
    private LocalDateTime createdAt;

}
