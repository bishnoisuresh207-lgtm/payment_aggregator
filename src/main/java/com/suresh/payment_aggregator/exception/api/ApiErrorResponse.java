package com.suresh.payment_aggregator.exception.api;

import java.time.Instant;

public record ApiErrorResponse(boolean success, String code, String message, Instant timestamp) {
    public ApiErrorResponse(String code, String message) {
        this(false, code, message, Instant.now());
    }
}
