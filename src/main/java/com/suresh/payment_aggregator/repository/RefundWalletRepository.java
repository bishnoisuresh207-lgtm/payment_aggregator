package com.suresh.payment_aggregator.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.suresh.payment_aggregator.entity.Merchant;
import com.suresh.payment_aggregator.entity.RefundWallet;

public interface RefundWalletRepository extends JpaRepository<RefundWallet, Long> {
    Optional<RefundWallet> findTopByMerchantOrderByCreatedAtDesc(Merchant merchant);
    
}
