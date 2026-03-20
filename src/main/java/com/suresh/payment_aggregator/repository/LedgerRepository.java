package com.suresh.payment_aggregator.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.suresh.payment_aggregator.entity.Ledger;
import com.suresh.payment_aggregator.entity.Merchant;
import com.suresh.payment_aggregator.entity.Payment;
import com.suresh.payment_aggregator.entity.Reconciliation;
import com.suresh.payment_aggregator.enums.LedgerAccountType;
import com.suresh.payment_aggregator.enums.LedgerFundStatus;
import com.suresh.payment_aggregator.enums.LedgerReferenceType;

public interface LedgerRepository extends JpaRepository<Ledger, Long> {
    boolean existsByPayment(Payment payment);

    Optional<Ledger> findTopByOrderByCreatedAtDesc();

    Optional<Ledger> findTopByAccountTypeOrderByCreatedAtDesc(LedgerAccountType accountType);

    Optional<Ledger> findTopByMerchantAndAccountTypeOrderByCreatedAtDesc(Merchant merchant,
            LedgerAccountType accountType);

    Optional<Ledger> findTopByMerchantOrderByCreatedAtDesc(Merchant merchant);

    Optional<Ledger> findByReconciliationAndAccountType(Reconciliation recon, LedgerAccountType type);

    @Query("SELECT l.id FROM Ledger l WHERE l.reconciliation.reconId IN :reconIds")
    List<Long> findReconciliationIdsByReconciliation_ReconIdIn(@Param("reconIds") List<Long> reconIds);

    List<Ledger> findByMerchantAndAccountTypeAndReferenceTypeAndFundStatusAndTransactionDateLessThanEqual(
            Merchant merchant,
            LedgerAccountType accountType,
            LedgerReferenceType referenceType,
            LedgerFundStatus fundStatus,
            LocalDate date);
}
