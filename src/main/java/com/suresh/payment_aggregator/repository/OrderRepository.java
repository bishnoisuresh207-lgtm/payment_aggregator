package com.suresh.payment_aggregator.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.suresh.payment_aggregator.entity.Merchant;
import com.suresh.payment_aggregator.entity.Order;
import com.suresh.payment_aggregator.enums.OrderStatus;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByMerchantAndOrderRef(Merchant merchant, String orderRef);

    Optional<Order> findByOrderToken(String token);

    List<Order> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);

    List<Order> findByStatusAndCreatedAtBetweenOrderByCreatedAtDesc(OrderStatus status, LocalDateTime start,
            LocalDateTime end);
}
