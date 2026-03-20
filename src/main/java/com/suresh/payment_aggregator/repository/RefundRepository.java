package com.suresh.payment_aggregator.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.suresh.payment_aggregator.entity.Merchant;
import com.suresh.payment_aggregator.entity.Order;
import com.suresh.payment_aggregator.entity.Refund;
import com.suresh.payment_aggregator.enums.RefundStatus;

public interface RefundRepository extends JpaRepository<Refund, Long> {
    Optional<Refund> findTopByOrderAndStatusNotOrderByRefundIdDesc(Order order, RefundStatus status);

    Optional<Refund> findByRefundTxnId(String refundTxnId);

    boolean existsByMerchantAndMerchantRef(Merchant merchant, String merchantRef);

    Optional<Refund> findTopByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);

    List<Refund> findByCreatedAtBetweenOrderByCreatedAtAsc(
            LocalDateTime start,
            LocalDateTime end);

    List<Refund> findByStatusIn(List<RefundStatus> status);
}
