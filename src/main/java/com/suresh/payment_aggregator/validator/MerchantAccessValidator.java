package com.suresh.payment_aggregator.validator;

import org.springframework.stereotype.Component;

import com.suresh.payment_aggregator.entity.AuthUsers;
import com.suresh.payment_aggregator.entity.MerchantBankDetails;
import com.suresh.payment_aggregator.entity.MerchantKyc;
import com.suresh.payment_aggregator.entity.MerchantOnboarding;
import com.suresh.payment_aggregator.enums.Status;
import com.suresh.payment_aggregator.exception.BusinessException;
import com.suresh.payment_aggregator.exception.ErrorCode;

@Component
public class MerchantAccessValidator {

    public void validateLoggedInUser(AuthUsers user) {
        if (user == null)
            throw new BusinessException(ErrorCode.USER_NOT_FOUND, "User not found");
    }

    public void validateOnboardingForEdit(MerchantOnboarding onboarding) {
        if (onboarding == null)
            throw new BusinessException(ErrorCode.ONBOARDING_NOT_FOUND, "OnBoarding Not Found");

        if (onboarding.getOnboardingStatus() == Status.VERIFIED)
            throw new BusinessException(ErrorCode.ONBOARDING_ALREADY_VERIFIED, "Onboarding Verified");
    }

    public void validateKycForEdit(MerchantKyc kyc) {
        if (kyc != null && kyc.getKycStatus() == Status.VERIFIED)
            throw new BusinessException(ErrorCode.KYC_ALREADY_VERIFIED, "KYC already verified");
    }

    public void validateBankDetailsForEdit(MerchantBankDetails bank) {
        if (bank != null && bank.getBankStatus() == Status.VERIFIED)
            throw new BusinessException(ErrorCode.BANK_ALREADY_VERIFIED, "Bank Details Verified");
    }

}
