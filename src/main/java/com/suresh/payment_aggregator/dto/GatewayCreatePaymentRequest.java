package com.suresh.payment_aggregator.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GatewayCreatePaymentRequest {
    private String gatewayOrderId;
    private String amount;
    private String currency;
    private String paymentMode;

    private String callbackUrl;
}
