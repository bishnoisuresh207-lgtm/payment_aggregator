package com.suresh.payment_aggregator.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.suresh.payment_aggregator.entity.AuthUsers;

public interface AuthUsersRepository extends JpaRepository<AuthUsers,Long> {
    AuthUsers findByEmailAndPassword(String email,String password);
    AuthUsers findByEmail(String email);
    boolean existsByEmail(String email);
}
