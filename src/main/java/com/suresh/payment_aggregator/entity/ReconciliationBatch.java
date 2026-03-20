package com.suresh.payment_aggregator.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.suresh.payment_aggregator.enums.ReconBatchStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "reconciliation_batch")
public class ReconciliationBatch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long batchId;
    @Column(name = "batch_ref", unique = false, nullable = false, length = 50)
    private String batchRef;

    @ManyToOne
    @JoinColumn(name = "channel_id", nullable = false)
    private Channel channel;

    @OneToOne
    @JoinColumn(name = "statement_id")
    private NodalStatementMaster statement;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    private Long totalRecords = 0L;
    private Long matchedCount = 0L;
    private Long bankOnlyCount = 0L;
    private Long amountMismatchCount = 0L;
    private Long statusMismatchCount = 0L;
    private Long duplicateCount = 0L;

    @Enumerated(EnumType.STRING)
    @Column(name = "batch_status", nullable = false, length = 20)
    private ReconBatchStatus batchStatus;

    @Column(name = "total_amount", precision = 18, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "match_amount", precision = 18, scale = 2)
    private BigDecimal matchAmount = BigDecimal.ZERO;

    @Column(name = "refund_amount", precision = 18, scale = 2)
    private BigDecimal refundAmount = BigDecimal.ZERO;

    private LocalDate settlementDate;
    private LocalDateTime completedAt;
    @CreationTimestamp
    private LocalDateTime startedAt;
}