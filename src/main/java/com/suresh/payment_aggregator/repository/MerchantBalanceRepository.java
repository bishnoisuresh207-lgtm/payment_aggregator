package com.suresh.payment_aggregator.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.suresh.payment_aggregator.entity.Merchant;
import com.suresh.payment_aggregator.entity.MerchantBalance;

public interface MerchantBalanceRepository extends JpaRepository<MerchantBalance, Long> {
    Optional<MerchantBalance> findTopByMerchantOrderByCreatedAtDesc(Merchant merchant);
}
