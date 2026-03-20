package com.suresh.payment_aggregator.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.suresh.payment_aggregator.entity.MerchantKyc;
import com.suresh.payment_aggregator.entity.MerchantOnboarding;

public interface MerchantKycRepository extends JpaRepository<MerchantKyc,Long> {
    boolean existsByOnboarding(MerchantOnboarding onBoarding);
    MerchantKyc findByOnboarding(MerchantOnboarding onBoarding);
}
