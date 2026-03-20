package com.suresh.payment_aggregator.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.suresh.payment_aggregator.entity.AuthUsers;
import com.suresh.payment_aggregator.entity.MerchantOnboarding;
import com.suresh.payment_aggregator.enums.Status;

public interface MerchantOnboardingRepository extends JpaRepository<MerchantOnboarding,Long>{
    boolean existsByAuthUser(AuthUsers authUser);
    MerchantOnboarding findByAuthUser(AuthUsers authUser);
    List<MerchantOnboarding> findByOnboardingStatus(Status status);
    
}
