package com.suresh.payment_aggregator.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.suresh.payment_aggregator.dto.PaymentGatewayResponse;
import com.suresh.payment_aggregator.dto.PaymentInitRequest;
import com.suresh.payment_aggregator.dto.PaymentInitResponse;
import com.suresh.payment_aggregator.dto.PaymentWebhookRequest;
import com.suresh.payment_aggregator.entity.Merchant;
import com.suresh.payment_aggregator.entity.Order;
import com.suresh.payment_aggregator.entity.Payment;
import com.suresh.payment_aggregator.enums.CommissionType;
import com.suresh.payment_aggregator.enums.OrderStatus;
import com.suresh.payment_aggregator.enums.PaymentReconStatus;
import com.suresh.payment_aggregator.enums.PaymentStatus;
import com.suresh.payment_aggregator.exception.BusinessException;
import com.suresh.payment_aggregator.exception.ErrorCode;
import com.suresh.payment_aggregator.repository.OrderRepository;
import com.suresh.payment_aggregator.repository.PaymentRepository;

import jakarta.transaction.Transactional;

@Service
public class PaymentService {
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private PaymentRepository paymentRepository;
    @Autowired
    private PaymentGatewayService paymentGatewayService;

    @Transactional
    public PaymentInitResponse initPayment(PaymentInitRequest paymentInit) {
        if (paymentInit.getOrderToken() == null || paymentInit.getOrderToken().isBlank()) {
            throw new BusinessException(ErrorCode.ORDER_TOKEN_NOT_FOUND, "Order token required");
        }
        if (paymentInit.getPaymentMode() == null)
            throw new BusinessException(ErrorCode.PAYMENT_MODE_NOT_FOUND, "PaymentMode required");

        Order order = orderRepository.findByOrderToken(paymentInit.getOrderToken())
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND, "Invalid order Token"));

        if (order.getStatus() == OrderStatus.PAID) {
            throw new BusinessException(ErrorCode.ORDER_PAID, "Order already paid");
        }
        if (order.getStatus() == OrderStatus.CANCELLED)
            throw new BusinessException(ErrorCode.ORDER_CANCELLED, "Order is cancelled");

        Payment payment = paymentRepository.findByOrder(order).orElse(null);
        if (payment == null) {
            Merchant merchant = order.getMerchant();
            BigDecimal grossAmount = order.getAmount();
            BigDecimal commission;
            if (merchant.getCommissionType() == CommissionType.FLAT)
                commission = merchant.getCommissionValue();
            else
                commission = grossAmount.multiply(merchant.getCommissionValue()).divide(new BigDecimal("100"), 2,
                        RoundingMode.HALF_UP);
            BigDecimal gst = commission.multiply(new BigDecimal("0.18")).setScale(2, RoundingMode.HALF_UP);
            BigDecimal platformFee = commission.add(gst);
            BigDecimal netAmount = grossAmount.subtract(platformFee);

            if (commission.compareTo(grossAmount) >= 0)
                throw new BusinessException(ErrorCode.PAYMENT_AMOUNT_TOO_LOW, "PAYMENT_AMOUNT_TOO_LOW");

            payment = new Payment();
            payment.setOrder(order);
            payment.setGrossAmount(order.getAmount());
            payment.setPlatformFee(platformFee);
            payment.setGstAmount(gst);
            payment.setNetAmount(netAmount);
            payment.setRetryCount(0);

        }
        if (payment != null && payment.getStatus() != null) {
            switch (payment.getStatus()) {
                case AUTHORIZED, CREATED -> {
                    throw new BusinessException(ErrorCode.PAYMENT_IN_PROGRESS, "Payment already in progress");
                }
                case CAPTURED -> {
                    throw new BusinessException(ErrorCode.PAYMENT_ALREADY_SUCCESS, "Payment already completed");
                }
                case REFUNDED -> {
                    throw new BusinessException(ErrorCode.PAYMENT_REFUNDED, "Payment already refunded");
                }
                case FAILED, CANCELLED, EXPIRED -> {
                    payment.setRetryCount(payment.getRetryCount() + 1);
                }
            }
            // if (payment.getRetryCount() > 5)
            // throw new BusinessException(ErrorCode.RETRY_LIMIT_EXCEEDED,
            // "Maximum payment attempts reached");
        }
        order.setStatus(OrderStatus.INITIATED);
        orderRepository.save(order);
        payment.setReconStatus(PaymentReconStatus.NOT_RECONCILED);
        payment.setStatus(PaymentStatus.CREATED);
        payment.setProviderReference(null);
        payment.setPaymentMode(paymentInit.getPaymentMode());
        payment.setFailureReason(null);

        PaymentGatewayResponse gatewayResponse = paymentGatewayService.createPayment(payment);
        payment.setGatewayOrderId(gatewayResponse.getGatewayOrderId());
        paymentRepository.save(payment);
        return new PaymentInitResponse(gatewayResponse.getPaymentUrl());
    }

    @Transactional
    public void handleWebhook(PaymentWebhookRequest request) {
        if (request.getGatewayOrderId() == null)
            throw new BusinessException(ErrorCode.GATEWAY_ORDER_ID_NOT_FOUND, "Gateway OrderId can't be null");

        if (request.getStatus() == null)
            throw new BusinessException(ErrorCode.PAYMENT_STATUS_NOT_FOUND, "Payment Status can't be null");

        Payment payment = paymentRepository.findByGatewayOrderId(request.getGatewayOrderId()).orElseThrow(
                () -> new BusinessException(ErrorCode.GATEWAY_ORDER_ID_NOT_FOUND, "Invalid Gateway order id."));

        if (payment.getStatus() == PaymentStatus.CAPTURED) {
            throw new BusinessException(ErrorCode.PAYMENT_ALREADY_SUCCESS, "Payment already success");
        }

        if ("SUCCESS".equalsIgnoreCase(request.getStatus())) {

            if (request.getPaymentId() == null)
                throw new BusinessException(ErrorCode.PAYMENT_ID_NOT_FOUND, "PaymentId required");

            payment.setProviderReference(request.getPaymentId());
            payment.setFailureReason(null);
            payment.setStatus(PaymentStatus.CAPTURED);
            payment.setCapturedAt(LocalDateTime.now());
            payment.getOrder().setStatus(OrderStatus.PAID);

        } else if ("FAILED".equalsIgnoreCase(request.getStatus())) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(request.getFailureReason());
            payment.getOrder().setStatus(OrderStatus.FAILED);
            payment.setRetryCount(payment.getRetryCount() + 1);

        } else if ("CANCELLED".equalsIgnoreCase(request.getStatus())) {
            payment.setStatus(PaymentStatus.CANCELLED);
            payment.setFailureReason("User cancelled payment");
            payment.getOrder().setStatus(OrderStatus.CANCELLED);
            payment.setRetryCount(payment.getRetryCount() + 1);

        } else if ("EXPIRED".equalsIgnoreCase(request.getStatus())) {
            payment.setStatus(PaymentStatus.EXPIRED);
            payment.setFailureReason("Payment session expired");
            payment.getOrder().setStatus(OrderStatus.FAILED);
            payment.setRetryCount(payment.getRetryCount() + 1);
        }
        paymentRepository.save(payment);
    }
}
