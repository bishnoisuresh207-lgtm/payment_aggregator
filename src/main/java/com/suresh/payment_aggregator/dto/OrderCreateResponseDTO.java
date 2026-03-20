package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;

import com.suresh.payment_aggregator.enums.OrderStatus;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderCreateResponseDTO {
    String orderToken;
    BigDecimal amount;
    private OrderStatus status;

    public OrderCreateResponseDTO(String orderToken, BigDecimal amount, OrderStatus status) {
        this.orderToken = orderToken;
        this.amount = amount;
        this.status = status;
    }
}
