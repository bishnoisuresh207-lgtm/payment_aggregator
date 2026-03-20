package com.suresh.payment_aggregator.service;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.suresh.payment_aggregator.dto.GatewayCreatePaymentRequest;
import com.suresh.payment_aggregator.dto.GatewayRefundRequestDTO;
import com.suresh.payment_aggregator.dto.GatewayRefundResponseDTO;
import com.suresh.payment_aggregator.dto.PaymentGatewayResponse;
import com.suresh.payment_aggregator.entity.MerchantBankDetails;
import com.suresh.payment_aggregator.entity.MerchantOnboarding;
import com.suresh.payment_aggregator.entity.Payment;
import com.suresh.payment_aggregator.entity.Refund;
import com.suresh.payment_aggregator.enums.PaymentMode;
import com.suresh.payment_aggregator.repository.MerchantBankDetailsRepository;

@Service
public class PaymentGatewayService {
    @Autowired
    private MerchantBankDetailsRepository bankRepository;
    @Value("${payment.webhook.url}")
    private String webhookUrl;

    public PaymentGatewayResponse createPayment(Payment payment) {
        GatewayCreatePaymentRequest req = new GatewayCreatePaymentRequest();
        String gatewayOrderId = payment.getPaymentMode() + "_ORD_" + System.currentTimeMillis();

        req.setGatewayOrderId(gatewayOrderId);
        req.setAmount(payment.getGrossAmount().toString());
        req.setPaymentMode(payment.getPaymentMode().name());
        req.setCallbackUrl(webhookUrl);
        // Webhook callback url send

        PaymentGatewayResponse response = new PaymentGatewayResponse();
        response.setGatewayOrderId(gatewayOrderId);
        if (payment.getPaymentMode() == PaymentMode.UPI) {
            MerchantOnboarding onboarding = payment.getOrder().getMerchant().getOnboarding();
            MerchantBankDetails bank = bankRepository.findByOnboarding(onboarding);
            response.setPaymentUrl("upi://pay?"
                    + "pa=" + bank.getUpiId()
                    + "&pn=" + onboarding.getBusinessName()
                    + "&am=" + payment.getGrossAmount()
                    + "&tr=" + gatewayOrderId);
        } else {
            response.setPaymentUrl("https://checkout.payment-aggregator.com/pay/" + gatewayOrderId);
        }
        return response;
    }

    public GatewayRefundResponseDTO refund(Refund refund) {
        // Payment payment = refund.getPayment();

        // Reconciliation recon = reconRepository
        // .findByPaymentAndStatusAndTxnType(payment, ReconciliationStatus.MATCH,
        // TxnType.CREDIT).orElse(null);
        // Channel channel = recon.getReconBatch().getChannel();

        GatewayRefundRequestDTO requestDTO = new GatewayRefundRequestDTO();
        GatewayRefundResponseDTO response = new GatewayRefundResponseDTO();
        requestDTO.setAmount(refund.getRefundAmount());
        requestDTO.setPaymentId(refund.getPaymentTxnId());
        requestDTO.setRefundRef(refund.getRefundReference());
        requestDTO.setReason(refund.getReason());

        response.setAmount(requestDTO.getAmount());
        response.setCreatedAt(LocalDateTime.now());
        response.setRefundRef("TXN-" + System.currentTimeMillis());
        response.setStatus("SUCCESS");
        response.setMessage("Refund success.");
        return response;
    }

    public void merchantPayout() {

    }
}
