package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RefundRequestDTO {
    private String orderRef;
    private BigDecimal amount;
    private String reason;
    private String merchantRefundRef;
}
