package com.suresh.payment_aggregator.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.suresh.payment_aggregator.dto.PaymentInitRequest;
import com.suresh.payment_aggregator.dto.PaymentInitResponse;
import com.suresh.payment_aggregator.dto.PaymentWebhookRequest;
import com.suresh.payment_aggregator.service.PaymentService;

import jakarta.transaction.Transactional;

@RestController
@RequestMapping("/api/payment")
public class PaymentController {
    @Autowired
    private PaymentService paymentService;

    @PostMapping("/init")
    public ResponseEntity<PaymentInitResponse> initPayment(@RequestBody PaymentInitRequest paymentInit) {
        PaymentInitResponse response = paymentService.initPayment(paymentInit);
        return ResponseEntity.ok(response);
    }

    @Transactional
    @PostMapping("/webhook")
    public ResponseEntity<String> handleWebhook(@RequestBody PaymentWebhookRequest request) {
        paymentService.handleWebhook(request);
        return ResponseEntity.ok("ok");
    }
    
}
