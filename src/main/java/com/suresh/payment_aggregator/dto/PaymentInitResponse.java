package com.suresh.payment_aggregator.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentInitResponse {
    private String paymentUrl;

    public PaymentInitResponse(String paymentUrl) {
        this.paymentUrl = paymentUrl;
    }

}
