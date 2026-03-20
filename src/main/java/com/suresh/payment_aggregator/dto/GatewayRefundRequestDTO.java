package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GatewayRefundRequestDTO {
    private String paymentId;
    private BigDecimal amount;
    private String refundRef;
    private String reason;
}
