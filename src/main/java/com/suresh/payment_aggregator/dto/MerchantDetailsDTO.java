package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.suresh.payment_aggregator.enums.*;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MerchantDetailsDTO {

    private Long merchantId;

    // Basic
    private String mobile;
    private String email;
    private String address;

    // Business / Onboarding
    private String businessName;
    private BusinessCategory businessCategory;
    private BusinessType businessType;
    private LocalDateTime createdAt;
    private Status onboardingStatus;
    private LocalDateTime onboardingDecisionAt;
    private String onboardingRejectionReason;
    private String onboardingDecisionBy;

    // KYC
    private String panMasked;
    private String aadhaarMasked;
    private String gstMasked;
    private String panDocumentUrl;
    private String aadhaarDocumentUrl;
    private String gstDocumentUrl;
    private Status kycStatus;
    private LocalDateTime kycDecisionAt;
    private String kycDecisionBy;
    private String kycRejectionReason;

    // Bank
    private String accountNumberMasked;
    private String ifsc;
    private String bankName;
    private String accountHolderName;
    private Status bankStatus;
    private LocalDateTime bankDecisionAt;
    private String bankDecisionBy;
    private String bankRejectionReason;

    // Merchant
    private String merchantCode;
    private CommissionType commissionType;
    private BigDecimal commissionValue;
    private SettlementCycle settlementCycle;
    private MerchantStatus merchantStatus;
    private LocalDateTime activatedAt;
    private String actionBy;
    private LocalDateTime actionAt;
    private String actionReason;

    
}
