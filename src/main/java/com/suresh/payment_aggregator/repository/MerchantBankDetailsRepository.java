package com.suresh.payment_aggregator.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.suresh.payment_aggregator.entity.MerchantBankDetails;
import com.suresh.payment_aggregator.entity.MerchantOnboarding;

public interface MerchantBankDetailsRepository extends JpaRepository<MerchantBankDetails,Long> {
    boolean existsByOnboarding(MerchantOnboarding onBoarding);
    MerchantBankDetails findByOnboarding(MerchantOnboarding onBoarding);
}
