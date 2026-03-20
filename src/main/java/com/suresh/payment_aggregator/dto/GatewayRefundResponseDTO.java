package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GatewayRefundResponseDTO {
    private String refundRef;
    private String status;
    private BigDecimal amount;
    private String message;
    private LocalDateTime createdAt;
}
