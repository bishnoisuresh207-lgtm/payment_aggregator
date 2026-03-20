package com.suresh.payment_aggregator.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import com.suresh.payment_aggregator.entity.Admin;
import com.suresh.payment_aggregator.entity.AuthUsers;
import com.suresh.payment_aggregator.entity.Admin.AdminType;

public interface AdminRepository extends JpaRepository<Admin , Long>{    
    Admin findByAuthUsers(AuthUsers authUser);
    Optional <Admin> findByAdminType(AdminType adminType);
}
