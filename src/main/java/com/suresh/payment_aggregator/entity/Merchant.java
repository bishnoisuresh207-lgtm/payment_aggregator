package com.suresh.payment_aggregator.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.suresh.payment_aggregator.enums.CommissionType;
import com.suresh.payment_aggregator.enums.MerchantStatus;
import com.suresh.payment_aggregator.enums.SettlementCycle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "merchants")
public class Merchant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long merchantId;

    @OneToOne
    @JoinColumn(name = "auth_user_id", nullable = false, unique = true)
    private AuthUsers authUser;

    @OneToOne
    @JoinColumn(name = "onboarding_id", nullable = false, unique = true)
    private MerchantOnboarding onboarding;

    @Column(unique = true)
    private String merchantCode;

    @Column(name = "api_key", unique = true, nullable = false)
    private String apiKey;

    @Column(name = "api_secret", nullable = false)
    private String apiSecret;

    @Enumerated(EnumType.STRING)
    private CommissionType commissionType;

    private BigDecimal commissionValue;

    @Enumerated(EnumType.STRING)
    private SettlementCycle settlementCycle;

    @Enumerated(EnumType.STRING)
    private MerchantStatus status = MerchantStatus.ACTIVE;

    @ManyToOne
    @JoinColumn(name = "action_By")
    private Admin actionBy;
    private LocalDateTime actionAt;
    private String actionReason;

    @CreationTimestamp
    private LocalDateTime activatedAt;

}
