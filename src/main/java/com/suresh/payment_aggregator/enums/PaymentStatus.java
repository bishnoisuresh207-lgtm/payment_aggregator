package com.suresh.payment_aggregator.enums;

public enum PaymentStatus {
    CREATED, // payment created
    AUTHORIZED, // bank approved, amount blocked
    CAPTURED, // money debited
    FAILED, // final failure
    CANCELLED, // user cancelled
    EXPIRED, // timeout
    REFUNDED // after refund
}
