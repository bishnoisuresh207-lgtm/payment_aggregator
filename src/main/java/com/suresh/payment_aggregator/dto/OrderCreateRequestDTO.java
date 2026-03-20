package com.suresh.payment_aggregator.dto;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderCreateRequestDTO {
    private String orderRef;
    private BigDecimal amount;
    private CustomerRequestDTO customer;
}
