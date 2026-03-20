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
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "merchant_bank_details")
public class MerchantBankDetails {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "onboarding_id", nullable = false, unique = true)
    private MerchantOnboarding onboarding;

    @Column(unique = true)
    private String upiId;
    private String accountHolderName;

    @Column(unique = true)
    private String accountNumber;
    private String ifsc;
    private String bankName;

    @Enumerated(EnumType.STRING)
    private Status bankStatus = Status.PENDING;

    @Column(length = 500)
    private String bankRejectionReason;

    private LocalDateTime bankDecisionAt;

    @ManyToOne
    @JoinColumn(name = "bank_decision_by")
    private Admin bankDecisionBy;
}
