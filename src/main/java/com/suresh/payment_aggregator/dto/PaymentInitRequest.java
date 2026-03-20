package com.suresh.payment_aggregator.dto;

import com.suresh.payment_aggregator.enums.PaymentMode;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentInitRequest {
    String orderToken;
    PaymentMode paymentMode;
}
