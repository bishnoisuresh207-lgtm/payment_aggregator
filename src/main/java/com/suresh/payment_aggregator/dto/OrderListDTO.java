package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.suresh.payment_aggregator.enums.OrderStatus;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderListDTO {
    private Long orderId;
    private String orderRef;
    private String merchantName;
    private String customerName;
    private String customerEmail;
    private BigDecimal amount;
    private OrderStatus status;
    private LocalDateTime createdAt;
}
