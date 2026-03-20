package com.suresh.payment_aggregator.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentWebhookRequest {
    private String gatewayOrderId;
    private String paymentId;
    private String status;
    private String failureReason;
}
