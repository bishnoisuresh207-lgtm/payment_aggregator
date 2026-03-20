package com.suresh.payment_aggregator.service;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.suresh.payment_aggregator.enums.MerchantStatus;
import com.suresh.payment_aggregator.enums.Status;
import com.suresh.payment_aggregator.exception.BusinessException;
import com.suresh.payment_aggregator.exception.ErrorCode;
import com.suresh.payment_aggregator.dto.MerchantDetailsDTO;
import com.suresh.payment_aggregator.dto.MerchantListDTO;
import com.suresh.payment_aggregator.dto.MerchantRejectDTO;
import com.suresh.payment_aggregator.entity.Admin;
import com.suresh.payment_aggregator.entity.AuthUsers;
import com.suresh.payment_aggregator.entity.Merchant;
import com.suresh.payment_aggregator.entity.MerchantBankDetails;
import com.suresh.payment_aggregator.entity.MerchantKyc;
import com.suresh.payment_aggregator.entity.MerchantOnboarding;
import com.suresh.payment_aggregator.repository.AdminRepository;
import com.suresh.payment_aggregator.repository.AuthUsersRepository;
import com.suresh.payment_aggregator.repository.MerchantBankDetailsRepository;
import com.suresh.payment_aggregator.repository.MerchantKycRepository;
import com.suresh.payment_aggregator.repository.MerchantOnboardingRepository;
import com.suresh.payment_aggregator.repository.MerchantRepository;
import com.suresh.payment_aggregator.validator.MerchantAccessValidator;

import jakarta.transaction.Transactional;

@Service
public class MerchantService {
    @Autowired
    private MerchantAccessValidator accessValidator;
    @Autowired
    private FileUploadService fileUploadService;
    @Autowired
    private MerchantOnboardingRepository onboardingRepository;
    @Autowired
    private MerchantKycRepository kycRepository;
    @Autowired
    private MerchantBankDetailsRepository bankRepository;
    @Autowired
    private MerchantRepository merchantRepository;
    @Autowired
    private AdminRepository adminRepository;
    @Autowired
    private AuthUsersRepository authUsersRepository;

    // Find
    public AuthUsers findAuthUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Long id = ((Number) auth.getPrincipal()).longValue();
        return authUsersRepository.findById(id).orElse(null);
    }

    private Admin findAdmin() {
        return adminRepository.findByAuthUsers(findAuthUser());
    }

    public MerchantOnboarding findOnboarding() {
        return onboardingRepository.findByAuthUser(findAuthUser());
    }

    public MerchantOnboarding findOnboarding(Long id) {
        return onboardingRepository.findById(id).orElse(null);
    }

    public MerchantKyc findKyc(MerchantOnboarding onboarding) {
        return kycRepository.findByOnboarding(onboarding);
    }

    public MerchantBankDetails findBankDetails(MerchantOnboarding onboarding) {
        return bankRepository.findByOnboarding(onboarding);
    }

    // Exists
    public boolean isexistsKyc(MerchantOnboarding onboarding) {
        return kycRepository.existsByOnboarding(onboarding);
    }

    public boolean isexistsBankDetails(MerchantOnboarding onboarding) {
        return bankRepository.existsByOnboarding(onboarding);
    }

    // Mask
    private String maskAadhaar(String aadhaar) {
        if (aadhaar == null)
            return null;
        if (aadhaar.length() != 12)
            return "INVALID_AADHAAR";
        return "**** **** " + aadhaar.substring(8);
    }

    private String maskPan(String pan) {
        if (pan == null)
            return null;
        pan = pan.trim();
        if (pan.length() != 10)
            return "INVALID_PAN";
        return pan.substring(0, 4) + "****" + pan.substring(9);
    }

    private String maskGst(String gst) {
        if (gst == null)
            return null;
        gst = gst.trim();
        if (gst.length() != 15)
            return "INVALID_GST";
        return gst.substring(0, 4) + "*********" + gst.substring(13);
    }

    private String maskAccount(String account) {
        if (account == null)
            return null;
        account = account.replace("\s", "");
        if (account.length() < 6)
            return "INVALID_ACCOUNT ";
        return "****" + account.substring(account.length() - 4);
    }

    // Generate Merchant Code
    private String generateMerchateCode() {
        Merchant merchant = merchantRepository.findFirstByOrderByMerchantIdDesc();
        YearMonth yearMonth = YearMonth.now();
        String month = String.format("%04d%02d", yearMonth.getYear(), yearMonth.getMonthValue());
        if (merchant == null)
            return "MRC-" + month + "-00001";
        String[] parts = merchant.getMerchantCode().split("-");
        String lastMerchantMonth = parts[1];
        String lastSequence = parts[2];
        if (!month.equals(lastMerchantMonth))
            return "MRC-" + month + "-00001";
        int number = Integer.parseInt(lastSequence);
        number++;
        return "MRC-" + month + "-" + String.format("%05d", number);
    }

    // View Merchant List
    public List<MerchantListDTO> getMerchantList(Status status) {
        List<MerchantOnboarding> onboardings = null;
        if (status == null)
            onboardings = onboardingRepository.findAll();
        else
            onboardings = onboardingRepository.findByOnboardingStatus(status);
        List<MerchantListDTO> dtoList = new ArrayList<>();
        for (MerchantOnboarding ob : onboardings) {
            if (status != null) {

            }
            MerchantKyc kyc = kycRepository.findByOnboarding(ob);
            MerchantBankDetails bank = bankRepository.findByOnboarding(ob);
            Merchant merchant = merchantRepository.findByOnboarding(ob);
            if (kyc == null)
                continue;
            if (bank == null)
                continue;
            MerchantListDTO dto = new MerchantListDTO(
                    ob.getId(),
                    ob.getBusinessName(),
                    ob.getBusinessCategory(),
                    ob.getBusinessType(),
                    ob.getCreatedAt(),
                    ob.getMobile(),
                    ob.getAuthUser().getEmail(),
                    kyc != null ? kyc.getKycStatus() : Status.PENDING,
                    bank != null ? bank.getBankStatus() : Status.PENDING,
                    ob != null ? ob.getOnboardingStatus() : Status.PENDING,
                    merchant != null ? merchant.getStatus() : null);
            dtoList.add(dto);
        }
        return dtoList;
    }

    // Merchant Details
    public MerchantDetailsDTO getMerchantDetails(Long id) {
        MerchantOnboarding onboarding = onboardingRepository.findById(id).orElse(null);
        if (onboarding == null)
            return null;
        MerchantKyc kyc = kycRepository.findByOnboarding(onboarding);
        MerchantBankDetails bank = bankRepository.findByOnboarding(onboarding);
        Merchant merchant = merchantRepository.findByOnboarding(onboarding);

        MerchantDetailsDTO details = new MerchantDetailsDTO();
        details.setMerchantId(id);

        // Basic
        details.setMobile(onboarding.getMobile());
        details.setEmail(onboarding.getAuthUser().getEmail());
        details.setAddress(onboarding.getAddress());

        // Business / Onboarding
        details.setBusinessName(onboarding.getBusinessName());
        details.setBusinessCategory(onboarding.getBusinessCategory());
        details.setBusinessType(onboarding.getBusinessType());
        details.setCreatedAt(onboarding.getCreatedAt());
        details.setOnboardingStatus(onboarding.getOnboardingStatus());
        details.setOnboardingDecisionAt(onboarding.getDecisionAt());
        details.setOnboardingRejectionReason(onboarding.getRejectionReason());
        details.setOnboardingDecisionBy(
                onboarding.getDecisionBy() != null ? onboarding.getDecisionBy().getFullName() : null);

        // KYC
        if (kyc != null) {
            details.setAadhaarMasked(maskAadhaar(kyc.getAadharNumber()));
            details.setPanMasked(maskPan(kyc.getPan()));
            details.setGstMasked(maskGst(kyc.getGst()));
            details.setPanDocumentUrl(kyc.getPanDocumentUrl());
            details.setAadhaarDocumentUrl(kyc.getAadhaarDocumentUrl());
            details.setGstDocumentUrl(kyc.getGstDocumentUrl());
            details.setKycStatus(kyc.getKycStatus());
            details.setKycDecisionAt(kyc.getKycDecisionAt());
            details.setKycDecisionBy(
                    kyc.getKycDecisionBy() != null ? kyc.getKycDecisionBy().getFullName() : null);
            details.setKycRejectionReason(kyc.getKycRejectionReason());
        }
        // Bank
        if (bank != null) {
            details.setAccountNumberMasked(maskAccount(bank.getAccountNumber()));
            details.setIfsc(bank.getIfsc());
            details.setBankName(bank.getBankName());
            details.setAccountHolderName(bank.getAccountHolderName());
            details.setBankStatus(bank.getBankStatus());
            details.setBankDecisionAt(bank.getBankDecisionAt());
            details.setBankDecisionBy(
                    bank.getBankDecisionBy() != null ? bank.getBankDecisionBy().getFullName() : null);
            details.setBankRejectionReason(
                    bank.getBankRejectionReason() != null ? bank.getBankRejectionReason() : null);
        }

        // Merchant
        if (merchant != null) {
            details.setMerchantCode(merchant.getMerchantCode());
            details.setCommissionType(merchant.getCommissionType());
            details.setCommissionValue(merchant.getCommissionValue());
            details.setSettlementCycle(merchant.getSettlementCycle());
            details.setMerchantStatus(merchant.getStatus());
            details.setActivatedAt(merchant.getActivatedAt());
            details.setActionAt(merchant.getActionAt());
            details.setActionReason(merchant.getActionReason());
            details.setActionBy(merchant.getActionBy() != null ? merchant.getActionBy().getFullName() : null);
        }
        return details;
    }

    // KYC Status Update
    public void updateKycStatus(Long merchantId, Status status, String reason) {
        MerchantOnboarding onboarding = findOnboarding(merchantId);
        if (onboarding == null)
            return;
        MerchantKyc kyc = kycRepository.findByOnboarding(onboarding);
        kyc.setKycStatus(status);
        kyc.setKycDecisionAt(LocalDateTime.now());
        kyc.setKycDecisionBy(findAdmin());
        if (status != Status.VERIFIED)
            kyc.setKycRejectionReason(reason);
        else
            kyc.setKycRejectionReason(null);
        kycRepository.save(kyc);
    }

    // Bank Status Update
    public void updateBankStatus(Long merchantId, Status status, String reason) {
        MerchantOnboarding onboarding = findOnboarding(merchantId);
        if (onboarding == null)
            return;
        MerchantBankDetails bank = bankRepository.findByOnboarding(onboarding);
        bank.setBankDecisionAt(LocalDateTime.now());
        bank.setBankStatus(status);
        bank.setBankDecisionBy(findAdmin());
        if (status != Status.VERIFIED)
            bank.setBankRejectionReason(reason);
        else
            bank.setBankRejectionReason(null);
        bankRepository.save(bank);
    }

    // Merchant Final Aprove (SUPER ADMIN)
    @Transactional
    public void verifyMerchant(Merchant merchant, Long id) {
        MerchantOnboarding onboarding = findOnboarding(id);
        Merchant merchant2 = merchantRepository.findByOnboarding(onboarding);
        if (merchant2 == null) {
            merchant2 = new Merchant();
            merchant2.setMerchantCode(generateMerchateCode());
            merchant2.setOnboarding(onboarding);
            merchant2.setAuthUser(onboarding.getAuthUser());
        }
        merchant2.setCommissionType(merchant.getCommissionType());
        merchant2.setCommissionValue(merchant.getCommissionValue());
        merchant2.setSettlementCycle(merchant.getSettlementCycle());
        merchant2.setStatus(MerchantStatus.ACTIVE);
        merchant2.setActionBy(findAdmin());

        onboarding.setOnboardingStatus(Status.VERIFIED);
        onboarding.setDecisionAt(LocalDateTime.now());
        onboarding.setDecisionBy(findAdmin());
        onboardingRepository.save(onboarding);
        merchantRepository.save(merchant2);
    }

    // Merchant Final Reject (SUPER ADMIN)
    public void rejectMerchant(MerchantRejectDTO rejectDTO) {
        MerchantOnboarding onboarding = findOnboarding(rejectDTO.getMerchantId());
        if (onboarding != null) {
            onboarding.setRejectionReason(rejectDTO.getRejectionReason());
            onboarding.setDecisionAt(LocalDateTime.now());
            onboarding.setOnboardingStatus(Status.REJECTED);
            onboarding.setDecisionBy(findAdmin());
            onboardingRepository.save(onboarding);
        }
    }

    // Merchant Status
    public void updateMerchantStatus(Long merchantId, MerchantStatus status, String reason) {
        MerchantOnboarding onboarding = findOnboarding(merchantId);
        if (onboarding == null)
            return;
        Merchant merchant = merchantRepository.findByOnboarding(onboarding);
        merchant.setActionAt(LocalDateTime.now());
        merchant.setStatus(status);
        merchant.setActionBy(findAdmin());
        if (status != MerchantStatus.ACTIVE)
            merchant.setActionReason(reason);
        else
            merchant.setActionReason(null);
        merchantRepository.save(merchant);
    }

    // Update Business Details
    public MerchantOnboarding getOnboardingForEdit() {
        MerchantOnboarding onboarding = findOnboarding();
        if (onboarding == null)
            return new MerchantOnboarding();
        accessValidator.validateOnboardingForEdit(onboarding);
        return onboarding;
    }

    public void updateBusiness(MerchantOnboarding onboarding) {
        AuthUsers user = findAuthUser();
        accessValidator.validateLoggedInUser(user);

        MerchantOnboarding oldOnboarding = onboardingRepository.findByAuthUser(user);
        if (oldOnboarding != null) {
            accessValidator.validateOnboardingForEdit(oldOnboarding);
            onboarding.setId(oldOnboarding.getId());
            onboarding.setOnboardingStatus(oldOnboarding.getOnboardingStatus());
        } else {
            onboarding.setOnboardingStatus(Status.PENDING);
            onboarding.setCreatedAt(LocalDateTime.now());
        }
        onboarding.setAuthUser(user);
        onboardingRepository.save(onboarding);
    }

    // Update Kyc
    public MerchantKyc getKycForEdit() {
        MerchantOnboarding onboarding = findOnboarding();
        accessValidator.validateOnboardingForEdit(onboarding);
        MerchantKyc kyc = findKyc(onboarding);
        accessValidator.validateKycForEdit(kyc);
        return kyc != null ? kyc : new MerchantKyc();
    }

    public void updateKyc(MerchantKyc kyc, MultipartFile aadhaarCardUrl, MultipartFile panCardUrl,
            MultipartFile gstCardUrl) throws FileNotFoundException, IOException {
        MerchantOnboarding onboarding = findOnboarding();
        accessValidator.validateOnboardingForEdit(onboarding);
        MerchantKyc oldKyc = findKyc(onboarding);
        accessValidator.validateKycForEdit(oldKyc);

        if (aadhaarCardUrl.isEmpty() || panCardUrl.isEmpty() || gstCardUrl.isEmpty())
            throw new BusinessException(ErrorCode.FILE_EMPTY, "Upload document first.");

        if (!fileUploadService.allowedExtension(aadhaarCardUrl.getOriginalFilename())
                || !fileUploadService.allowedExtension(panCardUrl.getOriginalFilename())
                || !fileUploadService.allowedExtension(gstCardUrl.getOriginalFilename()))
            throw new BusinessException(ErrorCode.EXTENSION_NOT_ALLOWED,
                    "This file type is not allowed. Please upload a .jpg, .png, or .jpeg file.");

        String aadhaarCard = fileUploadService.changeFileName(aadhaarCardUrl);
        String panCard = fileUploadService.changeFileName(panCardUrl);
        String gstCard = fileUploadService.changeFileName(gstCardUrl);

        try {
            fileUploadService.writeFile(aadhaarCardUrl, aadhaarCard);
            fileUploadService.writeFile(panCardUrl, panCard);
            fileUploadService.writeFile(gstCardUrl, gstCard);
        } catch (Exception e) {
            if (aadhaarCard != null)
                fileUploadService.deleteFile(aadhaarCard);
            if (panCard != null)
                fileUploadService.deleteFile(panCard);
            if (gstCard != null)
                fileUploadService.deleteFile(gstCard);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "Failed to upload documents. Please try again.");
        }

        if (oldKyc != null) {
            fileUploadService.deleteFile(oldKyc.getAadhaarDocumentUrl());
            fileUploadService.deleteFile(oldKyc.getPanDocumentUrl());
            fileUploadService.deleteFile(oldKyc.getGstDocumentUrl());
        }
        kyc.setAadhaarDocumentUrl(aadhaarCard);
        kyc.setPanDocumentUrl(panCard);
        kyc.setGstDocumentUrl(gstCard);
        kyc.setOnboarding(onboarding);
        kyc.setKycStatus(Status.PENDING);
        try {
            kycRepository.save(kyc);
        } catch (Exception e) {
            fileUploadService.deleteFile(aadhaarCard);
            fileUploadService.deleteFile(panCard);
            fileUploadService.deleteFile(gstCard);
            throw new BusinessException(ErrorCode.KYC_DUPLICATE, "Aadhaar / PAN / GST already exists.");
        }
    }

    // Update Bank Details
    public MerchantBankDetails getBankDetailsForEdit() {
        MerchantOnboarding onboarding = findOnboarding();
        accessValidator.validateOnboardingForEdit(onboarding);
        MerchantBankDetails bank = findBankDetails(onboarding);
        accessValidator.validateBankDetailsForEdit(bank);
        return bank != null ? bank : new MerchantBankDetails();
    }

    public void updateBank(MerchantBankDetails bankDetails) {
        MerchantOnboarding onboarding = findOnboarding();
        accessValidator.validateOnboardingForEdit(onboarding);
        MerchantBankDetails oldBank = findBankDetails(onboarding);
        accessValidator.validateBankDetailsForEdit(oldBank);
        if (oldBank != null)
            bankDetails.setId(oldBank.getId());
        bankDetails.setOnboarding(onboarding);
        bankDetails.setBankStatus(Status.PENDING);
        bankRepository.save(bankDetails);
    }

    // Get Merchant for api
    public Merchant getCurrentMerchant() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Long merchantId = (Long) auth.getPrincipal();
        return merchantRepository.findById(merchantId).orElse(null);
    }
}