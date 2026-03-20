package com.suresh.payment_aggregator.dto;

import java.time.LocalDateTime;

import com.suresh.payment_aggregator.enums.BusinessCategory;
import com.suresh.payment_aggregator.enums.BusinessType;
import com.suresh.payment_aggregator.enums.MerchantStatus;
import com.suresh.payment_aggregator.enums.Status;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MerchantListDTO {
    private Long merchantId;

    private String businessName;
    private BusinessCategory businessCategory;
    private BusinessType businessType;
    private LocalDateTime createdAt;
    private String mobile;
    private String email;
    private Status kycStatus;
    private Status bankStatus;
    private Status onboardingStatus;
    private MerchantStatus merchantStatus;

    public MerchantListDTO() {
    }

    public MerchantListDTO(
            Long merchantId,
            String businessName,
            BusinessCategory businessCategory,
            BusinessType businessType,
            LocalDateTime createdAt,
            String mobile,
            String email,
            Status kycStatus,
            Status bankStatus,
            Status onboardingStatus,
            MerchantStatus merchantStatus) {
        this.merchantId = merchantId;
        this.businessName = businessName;
        this.businessCategory = businessCategory;
        this.businessType = businessType;
        this.createdAt = createdAt;
        this.mobile = mobile;
        this.email = email;
        this.kycStatus = kycStatus;
        this.bankStatus = bankStatus;
        this.onboardingStatus = onboardingStatus;
        this.merchantStatus = merchantStatus;
    }
}
