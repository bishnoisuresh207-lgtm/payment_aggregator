package com.suresh.payment_aggregator.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.suresh.payment_aggregator.entity.Payment;
import com.suresh.payment_aggregator.entity.Reconciliation;
import com.suresh.payment_aggregator.entity.ReconciliationBatch;
import com.suresh.payment_aggregator.enums.ReconciliationStatus;
import com.suresh.payment_aggregator.enums.TxnType;

public interface ReconciliationRepository extends JpaRepository<Reconciliation, Long> {
        @Query("""
                            SELECT r.txnId
                            FROM Reconciliation r
                            WHERE r.status = :status
                              AND r.txnId IN :txnIds
                        """)
        Set<String> findMatchedTxnIds(
                        @Param("status") ReconciliationStatus status,
                        @Param("txnIds") List<String> txnIds);

        @Query("""
                        SELECT r
                        FROM Reconciliation r
                        LEFT JOIN r.merchant m
                        WHERE r.reconBatch = :batch
                        AND r.settlementState = com.suresh.payment_aggregator.enums.SettlementState.UNSETTLED
                        AND r.status = com.suresh.payment_aggregator.enums.ReconciliationStatus.MATCH
                        ORDER BY
                        CASE
                         WHEN m.settlementCycle = com.suresh.payment_aggregator.enums.SettlementCycle.T1 THEN 1
                         WHEN m.settlementCycle = com.suresh.payment_aggregator.enums.SettlementCycle.T2 THEN 2
                         WHEN m.settlementCycle IS NULL THEN 4
                         ELSE 3
                        END,
                        r.createAt ASC
                        """)
        List<Reconciliation> findUnsettledByBatchWithPriority(ReconciliationBatch batch);

        List<Reconciliation> findByReconBatch(ReconciliationBatch reconBatch);

        List<Reconciliation> findByReconBatchAndStatusIn(ReconciliationBatch reconBatch,
                        List<ReconciliationStatus> status);

        List<Reconciliation> findByCreateAtBetweenOrderByCreateAtDesc(LocalDateTime start, LocalDateTime end);

        List<Reconciliation> findByCreateAtGreaterThanEqualAndCreateAtLessThanAndStatusInOrderByCreateAtDesc(
                        LocalDateTime start, LocalDateTime end, List<ReconciliationStatus> status);

        List<Reconciliation> findByPaymentOrderByCreateAtDesc(Payment payment);

        Optional<Reconciliation> findByPaymentAndStatusAndTxnType(Payment payment, ReconciliationStatus status,
                        TxnType type);

}
