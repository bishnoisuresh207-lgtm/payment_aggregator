package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.suresh.payment_aggregator.enums.PaymentMode;
import com.suresh.payment_aggregator.enums.PaymentReconStatus;
import com.suresh.payment_aggregator.enums.PaymentStatus;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentListDTO {
    private Long paymentId;
    private String orderRef;
    private String merchantName;
    private BigDecimal amount;
    private PaymentMode paymentMode;
    private String providerReference;
    private PaymentStatus status;
    private PaymentReconStatus reconStatus;
    private boolean settled;
    private LocalDateTime createdAt;
}
