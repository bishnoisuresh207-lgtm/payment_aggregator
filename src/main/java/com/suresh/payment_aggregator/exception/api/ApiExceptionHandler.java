package com.suresh.payment_aggregator.exception.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.suresh.payment_aggregator.exception.BusinessException;

@RestControllerAdvice(annotations = RestController.class)
public class ApiExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleBusiness(BusinessException ex) {
        HttpStatus status = switch (ex.getErrorCode()) {
            case ORDER_NOT_FOUND,
                    PAYMENT_MODE_NOT_FOUND,
                    PAYMENT_AMOUNT_TOO_LOW,
                    PAYMENT_NOT_FOUND,
                    GATEWAY_ORDER_ID_NOT_FOUND,

                    ORDER_TOKEN_NOT_FOUND,
                    ORDER_CANCELLED,
                    ORDER_PAID,

                    PAYMENT_ID_NOT_FOUND,
                    PAYMENT_STATUS_NOT_FOUND,
                    PAYMENT_IN_PROGRESS,
                    PAYMENT_ALREADY_SUCCESS,
                    PAYMENT_REFUNDED,

                    RETRY_LIMIT_EXCEEDED,
                    REFUND_REQUEST_CREATED ->
                HttpStatus.NOT_FOUND;
            default -> HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(status).body(new ApiErrorResponse(ex.getErrorCode().name(), ex.getMessage()));
    }
}
