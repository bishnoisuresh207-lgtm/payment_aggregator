package com.suresh.payment_aggregator.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum Currency {
    INR,
    USD,
    EUR;

    @JsonCreator
    public static Currency from(String value) {
        return Currency.valueOf(value.toUpperCase());
    }
}
