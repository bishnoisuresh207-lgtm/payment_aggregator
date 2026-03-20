package com.suresh.payment_aggregator.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.suresh.payment_aggregator.entity.Otp;

public interface OtpRepository extends JpaRepository<Otp,Long>{
    Otp findByEmail(String email);
}
