package com.suresh.payment_aggregator.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.suresh.payment_aggregator.dto.OrderCreateRequestDTO;
import com.suresh.payment_aggregator.dto.OrderCreateResponseDTO;
import com.suresh.payment_aggregator.dto.RefundRequestDTO;
import com.suresh.payment_aggregator.dto.RefundResponseDTO;
import com.suresh.payment_aggregator.service.OrderService;
import com.suresh.payment_aggregator.service.RefundService;

@RestController
@RequestMapping("/api/merchant")
public class OrderController {
    @Autowired
    private OrderService orderService;
    @Autowired
    private RefundService refundService;

    @PostMapping("/orders")
    public ResponseEntity<OrderCreateResponseDTO> createOrder(@RequestBody OrderCreateRequestDTO order) {
        OrderCreateResponseDTO response = orderService.createOrder(order);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refund")
    public ResponseEntity<RefundResponseDTO> refund(@RequestBody RefundRequestDTO refund) {
        RefundResponseDTO response = refundService.refund(refund);
        return ResponseEntity.ok(response);
    }
}
