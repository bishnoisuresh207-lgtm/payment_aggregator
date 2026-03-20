package com.suresh.payment_aggregator.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MerchantRejectDTO {
    private Long merchantId;
    private String rejectionReason;
}
