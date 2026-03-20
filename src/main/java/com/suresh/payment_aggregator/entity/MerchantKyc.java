package com.suresh.payment_aggregator.entity;

import java.time.LocalDateTime;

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
@Table(name = "merchant_kyc")
public class MerchantKyc {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "onboarding_id", nullable = false, unique = true)
    private MerchantOnboarding onboarding;

    @Column(unique = true)
    private String pan;

    @Column(unique = true)
    private String gst;

    @Column(unique = true)
    private String aadharNumber;
    @Enumerated(EnumType.STRING)
    private Status kycStatus = Status.PENDING;

    private String aadhaarDocumentUrl;
    private String panDocumentUrl;
    private String gstDocumentUrl;

    @Column(length = 500)

    private String kycRejectionReason;

    private LocalDateTime kycDecisionAt;

    @ManyToOne
    @JoinColumn(name = "kyc_decision_by")
    private Admin kycDecisionBy;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public MerchantOnboarding getOnboarding() {
        return onboarding;
    }

    public void setOnboarding(MerchantOnboarding onboarding) {
        this.onboarding = onboarding;
    }

    public String getPan() {
        return pan;
    }

    public void setPan(String pan) {
        this.pan = pan;
    }

    public String getGst() {
        return gst;
    }

    public void setGst(String gst) {
        this.gst = gst;
    }

    public String getAadharNumber() {
        return aadharNumber;
    }

    public void setAadharNumber(String aadharNumber) {
        this.aadharNumber = aadharNumber;
    }

    public Status getKycStatus() {
        return kycStatus;
    }

    public void setKycStatus(Status kycStatus) {
        this.kycStatus = kycStatus;
    }

    public String getAadhaarDocumentUrl() {
        return aadhaarDocumentUrl;
    }

    public void setAadhaarDocumentUrl(String aadhaarDocumentUrl) {
        this.aadhaarDocumentUrl = aadhaarDocumentUrl;
    }

    public String getPanDocumentUrl() {
        return panDocumentUrl;
    }

    public void setPanDocumentUrl(String panDocumentUrl) {
        this.panDocumentUrl = panDocumentUrl;
    }

    public String getGstDocumentUrl() {
        return gstDocumentUrl;
    }

    public void setGstDocumentUrl(String gstDocumentUrl) {
        this.gstDocumentUrl = gstDocumentUrl;
    }

    public String getKycRejectionReason() {
        return kycRejectionReason;
    }

    public void setKycRejectionReason(String kycRejectionReason) {
        this.kycRejectionReason = kycRejectionReason;
    }

    public LocalDateTime getKycDecisionAt() {
        return kycDecisionAt;
    }

    public void setKycDecisionAt(LocalDateTime kycDecisionAt) {
        this.kycDecisionAt = kycDecisionAt;
    }

    public Admin getKycDecisionBy() {
        return kycDecisionBy;
    }

    public void setKycDecisionBy(Admin kycDecisionBy) {
        this.kycDecisionBy = kycDecisionBy;
    }

}
