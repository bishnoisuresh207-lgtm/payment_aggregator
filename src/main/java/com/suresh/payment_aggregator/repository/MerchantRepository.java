package com.suresh.payment_aggregator.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import com.suresh.payment_aggregator.entity.Merchant;
import com.suresh.payment_aggregator.entity.MerchantOnboarding;
import com.suresh.payment_aggregator.enums.MerchantStatus;

public interface MerchantRepository extends JpaRepository<Merchant, Long> {
    Merchant findByOnboarding(MerchantOnboarding onboarding);

    Merchant findFirstByOrderByMerchantIdDesc();

    List<Merchant> findByStatus(MerchantStatus status);

    Optional<Merchant> findByApiKey(String apiKey);
}
