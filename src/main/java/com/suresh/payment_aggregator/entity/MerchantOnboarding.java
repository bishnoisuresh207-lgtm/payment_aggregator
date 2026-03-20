package com.suresh.payment_aggregator.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.suresh.payment_aggregator.enums.BusinessCategory;
import com.suresh.payment_aggregator.enums.BusinessType;
import com.suresh.payment_aggregator.enums.Status;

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

@Entity
@Table(name = "merchant_onboarding")
public class MerchantOnboarding {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne
    @JoinColumn(name = "auth_user_id", nullable = false, unique = true)
    private AuthUsers authUser;

    @Column(nullable = false)
    private String businessName;
    private String address;

    @Column(nullable = false)
    private String mobile;

    @Enumerated(EnumType.STRING)
    private Status onboardingStatus = Status.PENDING;

    @Enumerated(EnumType.STRING)
    private BusinessType businessType;

    @Enumerated(EnumType.STRING)
    private BusinessCategory businessCategory;

    @CreationTimestamp
    private LocalDateTime createdAt;

    private LocalDateTime decisionAt;

    @ManyToOne
    @JoinColumn(name = "decision_by")
    private Admin decisionBy;

    @Column(length = 500)
    private String rejectionReason;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public AuthUsers getAuthUser() {
        return authUser;
    }

    public void setAuthUser(AuthUsers authUser) {
        this.authUser = authUser;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public Status getOnboardingStatus() {
        return onboardingStatus;
    }

    public void setOnboardingStatus(Status onboardingStatus) {
        this.onboardingStatus = onboardingStatus;
    }

    public BusinessType getBusinessType() {
        return businessType;
    }

    public void setBusinessType(BusinessType businessType) {
        this.businessType = businessType;
    }

    public BusinessCategory getBusinessCategory() {
        return businessCategory;
    }

    public void setBusinessCategory(BusinessCategory businessCategory) {
        this.businessCategory = businessCategory;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public LocalDateTime getDecisionAt() {
        return decisionAt;
    }

    public void setDecisionAt(LocalDateTime decisionAt) {
        this.decisionAt = decisionAt;
    }

    public Admin getDecisionBy() {
        return decisionBy;
    }

    public void setDecisionBy(Admin decisionBy) {
        this.decisionBy = decisionBy;
    }

}
