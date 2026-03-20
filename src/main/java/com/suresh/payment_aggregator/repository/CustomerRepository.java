package com.suresh.payment_aggregator.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import com.suresh.payment_aggregator.entity.Customer;
import com.suresh.payment_aggregator.entity.Merchant;

public interface CustomerRepository extends JpaRepository<Customer,Long>{
    Optional<Customer> findByMerchantAndEmailAndMobile(Merchant merchant,String email,String mobile);
    
}