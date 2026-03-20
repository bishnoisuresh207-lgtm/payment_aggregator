package com.suresh.payment_aggregator.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum PaymentMode {
    UPI,
    CARD,
    NETBANKING;

    @JsonCreator
    public static PaymentMode from(String value){
        return PaymentMode.valueOf(value.toUpperCase());
    }
}
