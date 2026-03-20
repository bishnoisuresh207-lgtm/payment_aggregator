package com.suresh.payment_aggregator.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.suresh.payment_aggregator.dto.GatewayRefundResponseDTO;
import com.suresh.payment_aggregator.dto.RefundRequestDTO;
import com.suresh.payment_aggregator.dto.RefundResponseDTO;
import com.suresh.payment_aggregator.entity.Ledger;
import com.suresh.payment_aggregator.entity.Merchant;
import com.suresh.payment_aggregator.entity.Order;
import com.suresh.payment_aggregator.entity.Payment;
import com.suresh.payment_aggregator.entity.Reconciliation;
import com.suresh.payment_aggregator.entity.Refund;
import com.suresh.payment_aggregator.entity.RefundWallet;
import com.suresh.payment_aggregator.enums.LedgerAccountType;
import com.suresh.payment_aggregator.enums.LedgerEntryType;
import com.suresh.payment_aggregator.enums.LedgerFundStatus;
import com.suresh.payment_aggregator.enums.LedgerReferenceType;
import com.suresh.payment_aggregator.enums.LedgerStatus;
import com.suresh.payment_aggregator.enums.MerchantStatus;
import com.suresh.payment_aggregator.enums.OrderStatus;
import com.suresh.payment_aggregator.enums.PaymentStatus;
import com.suresh.payment_aggregator.enums.ReconciliationStatus;
import com.suresh.payment_aggregator.enums.RefundStatus;
import com.suresh.payment_aggregator.enums.RefundTiming;
import com.suresh.payment_aggregator.enums.RefundType;
import com.suresh.payment_aggregator.enums.RefundWalletReferenceType;
import com.suresh.payment_aggregator.enums.SettlementState;
import com.suresh.payment_aggregator.enums.TxnType;
import com.suresh.payment_aggregator.exception.BusinessException;
import com.suresh.payment_aggregator.exception.ErrorCode;
import com.suresh.payment_aggregator.repository.LedgerRepository;
import com.suresh.payment_aggregator.repository.OrderRepository;
import com.suresh.payment_aggregator.repository.PaymentRepository;
import com.suresh.payment_aggregator.repository.ReconciliationRepository;
import com.suresh.payment_aggregator.repository.RefundRepository;
import com.suresh.payment_aggregator.repository.RefundWalletRepository;

import jakarta.transaction.Transactional;

@Service
public class RefundService {
    @Autowired
    private MerchantService merchantService;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private PaymentRepository paymentRepository;
    @Autowired
    private ReconciliationRepository reconRepository;
    @Autowired
    private RefundRepository refundRepository;
    @Autowired
    private PaymentGatewayService gatewayService;
    @Autowired
    private LedgerRepository ledgerRepository;
    @Autowired
    private RefundWalletRepository walletRepository;

    private String getLedgerRef() {
        Ledger ledger = ledgerRepository.findTopByOrderByCreatedAtDesc().orElse(null);
        if (ledger == null) {
            return "LR-00000001";
        }
        String lastRef = ledger.getLedgerRef();
        String numberPart = lastRef.substring(4);
        long nextNumber = Long.parseLong(numberPart) + 1;
        return String.format("LED-%08d", nextNumber);
    }

    private String createRefundRef() {
        LocalDate today = LocalDate.now();
        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.atTime(LocalTime.MAX);
        String date = today.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long number = 1;
        Optional<Refund> refund = refundRepository.findTopByCreatedAtBetweenOrderByCreatedAtDesc(start, end);
        if (refund.isPresent()) {
            String lastRef = refund.get().getRefundReference();
            String lastNumber = lastRef.substring(lastRef.lastIndexOf("-") + 1);
            number = Long.parseLong(lastNumber) + 1;
        }
        return "RF-" + date + "-" + String.format("%05d", number);
    }

    private String buildRefundMessage(RefundStatus status) {
        switch (status) {
            case HOLD:
                return "Refund is on hold. It will be processed after reconciliation or balance check.";

            case INITIATED:
                return "Refund initiated successfully.";

            case SUCCESS:
                return "Refund processed successfully.";

            case FAILED:
                return "Refund failed. Please try again.";

            default:
                return "Refund request created.";
        }
    }

    @Transactional
    public RefundResponseDTO refund(RefundRequestDTO request) {
        Merchant merchant = merchantService.getCurrentMerchant();
        if (merchant == null)
            throw new BusinessException(ErrorCode.MERCHANT_NOT_FOUND, "merchant not found");

        Order order = orderRepository.findByMerchantAndOrderRef(merchant, request.getOrderRef())
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND, "Order not found."));
        Payment payment = paymentRepository.findByOrder(order)
                .orElseThrow(() -> new BusinessException(ErrorCode.PAYMENT_NOT_FOUND, "Payment not found."));

        if (!order.getMerchant().getMerchantId().equals(merchant.getMerchantId()))
            throw new BusinessException(ErrorCode.MERCHANT_NOT_FOUND, "Invalid request.");

        if (order.getStatus() == OrderStatus.REFUND || payment.getStatus() == PaymentStatus.REFUNDED)
            throw new BusinessException(ErrorCode.PAYMENT_REFUNDED, "Already refund.");

        if (order.getStatus() != OrderStatus.PAID || payment.getStatus() != PaymentStatus.CAPTURED)
            throw new BusinessException(ErrorCode.PAYMENT_NOT_SUCCESS, "Payment not success.");

        BigDecimal alreadyRefunded = order.getRefundAmount() == null ? BigDecimal.ZERO : order.getRefundAmount();
        BigDecimal totalRefund = alreadyRefunded.add(request.getAmount());

        boolean requested = refundRepository.existsByMerchantAndMerchantRef(merchant, request.getMerchantRefundRef());
        if (requested)
            throw new BusinessException(ErrorCode.REFUND_REQUEST_CREATED, "Refund request alredy accepted.");

        if (totalRefund.compareTo(order.getAmount()) > 0)
            throw new BusinessException(ErrorCode.REFUND_AMOUNT_EXCEEDS, "Refund exceeds order amount.");

        RefundType type = order.getAmount().compareTo(request.getAmount()) == 0 ? RefundType.FULL : RefundType.PARTIAL;
        RefundTiming timing = null;
        boolean isSettled = Boolean.TRUE.equals(payment.getSettled());

        BigDecimal merchantDeducation = BigDecimal.ZERO;
        BigDecimal platformFee = BigDecimal.ZERO;
        BigDecimal refundAmount = BigDecimal.ZERO;

        // Reconciled but not settled and Full Refund
        if (!isSettled && type == RefundType.FULL) {
            timing = RefundTiming.BEFORE_SETTLEMENT;
            merchantDeducation = payment.getNetAmount();
            platformFee = payment.getGstAmount().add(payment.getPlatformFee());
            refundAmount = payment.getGrossAmount();
        }
        // UnSettled PARTIAL Refund and Settle
        else {
            timing = RefundTiming.AFTER_SETTLEMENT;
            merchantDeducation = request.getAmount();
            platformFee = BigDecimal.ZERO;
            refundAmount = request.getAmount();
        }
        Refund refund = new Refund();
        refund.setOrder(order);
        refund.setPayment(payment);
        refund.setMerchant(merchant);
        refund.setRefundReference(createRefundRef());
        refund.setRefundType(type);
        refund.setReason(request.getReason());
        refund.setIsSettle(false);
        refund.setRefundAmount(refundAmount);
        refund.setMerchantDeductionAmount(merchantDeducation);
        refund.setFeeReversedAmount(platformFee);
        refund.setMerchantRef(request.getMerchantRefundRef());
        refund.setPaymentTxnId(payment.getProviderReference());
        refund.setInitiatedAt(LocalDateTime.now());
        refund.setRefundTiming(timing);

        if (merchant.getStatus() != MerchantStatus.ACTIVE)
            refund.setStatus(RefundStatus.HOLD);
        else
            refund.setStatus(RefundStatus.INITIATED);

        refund = refundRepository.save(refund);

        if (totalRefund.compareTo(order.getAmount()) == 0) {
            order.setStatus(OrderStatus.REFUND);
        }
        order.setRefundAmount(totalRefund);
        orderRepository.save(order);

        refund = processRefund(refund);

        RefundResponseDTO responseDTO = new RefundResponseDTO();
        responseDTO.setRefundRef(refund.getRefundReference());
        responseDTO.setRefundAmount(refund.getRefundAmount());
        responseDTO.setCreatedAt(refund.getInitiatedAt());
        responseDTO.setRemainingRefundableAmount(order.getAmount().subtract(totalRefund));
        responseDTO.setTotalRefundedAmount(totalRefund);
        responseDTO.setOrderRef(order.getOrderRef());
        responseDTO.setStatus(refund.getStatus());
        return responseDTO;
    }

    public Refund processRefund(Refund refund) {
        RefundStatus status = refund.getStatus();
        if (status == RefundStatus.SUCCESS || status == RefundStatus.FAILED) {
            return refund;
        }
        Payment payment = refund.getPayment();
        Reconciliation recon = reconRepository
                .findByPaymentAndStatusAndTxnType(payment, ReconciliationStatus.MATCH, TxnType.CREDIT).orElse(null);
        if (recon == null) {
            refund.setStatus(RefundStatus.NOT_RECONCILED);
            refundRepository.save(refund);
            return refund;
        }

        Merchant merchant = refund.getMerchant();
        RefundTiming timing = refund.getRefundTiming();
        RefundWallet wallet = new RefundWallet();
        if (timing == RefundTiming.AFTER_SETTLEMENT) {
            wallet = walletRepository.findTopByMerchantOrderByCreatedAtDesc(merchant).orElse(null);
            boolean insufficientBalance = wallet == null ||
                    wallet.getBalanceAfter().subtract(refund.getRefundAmount()).compareTo(BigDecimal.ZERO) <= 0;
            if (insufficientBalance) {
                refund.setStatus(RefundStatus.INSUFFICIENT_BALANCE);
                return refund;
            }
        }

        GatewayRefundResponseDTO gatewayResponse = gatewayService.refund(refund);
        refund.setProcessedAt(LocalDateTime.now());
        if ("FAILED".equalsIgnoreCase(gatewayResponse.getStatus())) {
            refund.setStatus(RefundStatus.FAILED);
            refundRepository.save(refund);

            // update order table
            Order order = refund.getOrder();
            order.setRefundAmount(order.getRefundAmount().subtract(refund.getRefundAmount()));
            order.setStatus(OrderStatus.PAID);
            return refund;
        }

        else {
            if ("SUCCESS".equalsIgnoreCase(gatewayResponse.getStatus())) {
                refund.setStatus(RefundStatus.SUCCESS);
                refund.setRefundTxnId(gatewayResponse.getRefundRef());
                refundRepository.save(refund);
            }

            // Ledger or wallet update

            if (timing == RefundTiming.BEFORE_SETTLEMENT) {
                Ledger ledger = ledgerRepository.findByReconciliationAndAccountType(recon, LedgerAccountType.MERCHANT)
                        .orElse(null);
                recon.setSettlementState(SettlementState.REFUND);
                if (ledger != null) {
                    ledger.setFundStatus(LedgerFundStatus.REFUNDED);
                    ledger.setStatus(LedgerStatus.REVERSED);
                    ledgerRepository.save(ledger);

                    Ledger merchantLast = ledgerRepository.findTopByMerchantOrderByCreatedAtDesc(merchant).orElse(null);
                    Ledger feeLast = ledgerRepository.findTopByAccountTypeOrderByCreatedAtDesc(LedgerAccountType.FEE)
                            .orElse(null);

                    BigDecimal feeLastBalance = feeLast != null ? feeLast.getBalanceAfter() : BigDecimal.ZERO;
                    BigDecimal merchantLastBalance = merchantLast != null ? merchantLast.getBalanceAfter()
                            : BigDecimal.ZERO;
                    // merchant
                    Ledger merchantLedger = new Ledger();
                    merchantLedger.setLedgerRef(getLedgerRef());
                    merchantLedger.setAccountType(LedgerAccountType.MERCHANT);
                    merchantLedger.setMerchant(merchant);
                    merchantLedger.setPayment(payment);
                    merchantLedger.setReconciliation(recon);
                    merchantLedger.setType(LedgerEntryType.DEBIT);
                    merchantLedger.setReferenceType(LedgerReferenceType.REFUND);
                    merchantLedger.setFundStatus(LedgerFundStatus.REFUNDED);
                    merchantLedger.setStatus(LedgerStatus.REVERSED);
                    merchantLedger.setAmount(refund.getMerchantDeductionAmount());
                    merchantLedger
                            .setBalanceAfter(merchantLastBalance.subtract(refund.getMerchantDeductionAmount()));
                    merchantLedger.setTransactionDate(LocalDate.now());
                    ledgerRepository.save(merchantLedger);

                    // fee ledger
                    Ledger feeLedger = new Ledger();
                    feeLedger.setLedgerRef(getLedgerRef());
                    feeLedger.setAccountType(LedgerAccountType.FEE);
                    feeLedger.setMerchant(merchant);
                    feeLedger.setPayment(payment);
                    feeLedger.setReconciliation(recon);
                    feeLedger.setType(LedgerEntryType.DEBIT);
                    feeLedger.setReferenceType(LedgerReferenceType.REFUND);
                    feeLedger.setFundStatus(LedgerFundStatus.REFUNDED);
                    feeLedger.setStatus(LedgerStatus.REVERSED);
                    feeLedger.setAmount(refund.getFeeReversedAmount());
                    feeLedger.setBalanceAfter(feeLastBalance.subtract(refund.getFeeReversedAmount()));
                    feeLedger.setTransactionDate(LocalDate.now());
                    ledgerRepository.save(feeLedger);
                }
            }
            // WALLET DEBIT AFTER SETTLEMENT
            else if (timing == RefundTiming.AFTER_SETTLEMENT) {
                RefundWallet refundWallet = new RefundWallet();
                refundWallet.setMerchant(merchant);
                refundWallet.setRefund(refund);
                refundWallet.setAmount(refund.getRefundAmount());
                refundWallet.setType(LedgerEntryType.DEBIT);
                refundWallet.setBalanceAfter(wallet.getBalanceAfter().subtract(refund.getRefundAmount()));
                refundWallet.setReferenceType(RefundWalletReferenceType.REFUND_DEBIT);
                walletRepository.save(refundWallet);

                Ledger nodalLastLedger = ledgerRepository
                        .findTopByAccountTypeOrderByCreatedAtDesc(LedgerAccountType.NODAL).orElse(null);
                BigDecimal nodalLastBalance = nodalLastLedger != null ? nodalLastLedger.getBalanceAfter()
                        : BigDecimal.ZERO;

                // Nodal credit
                Ledger nodalLedger = new Ledger();
                nodalLedger.setLedgerRef(getLedgerRef());
                nodalLedger.setAccountType(LedgerAccountType.NODAL);
                nodalLedger.setMerchant(merchant);
                nodalLedger.setPayment(payment);
                nodalLedger.setReconciliation(recon);
                nodalLedger.setType(LedgerEntryType.CREDIT);
                nodalLedger.setReferenceType(LedgerReferenceType.WALLET);
                nodalLedger.setFundStatus(LedgerFundStatus.REFUNDED);
                nodalLedger.setStatus(LedgerStatus.REVERSED);
                nodalLedger.setAmount(refund.getFeeReversedAmount());
                nodalLedger.setBalanceAfter(nodalLastBalance.add(gatewayResponse.getAmount()));
                nodalLedger.setTransactionDate(LocalDate.now());
                ledgerRepository.save(nodalLedger);

            }
            payment.setStatus(PaymentStatus.REFUNDED);
            paymentRepository.save(payment);
        }
        return refund;
    }

    public void pendingRefund() {
        List<Refund> pendingRefund = refundRepository
                .findByStatusIn(List.of(RefundStatus.HOLD, RefundStatus.INSUFFICIENT_BALANCE));
        for (Refund refund : pendingRefund) {
            if (refund.getStatus() == RefundStatus.INSUFFICIENT_BALANCE || (refund.getStatus() == RefundStatus.HOLD &&
                    refund.getMerchant() != null && refund.getMerchant().getStatus() == MerchantStatus.ACTIVE)) {
                processRefund(refund);
            }
        }
    }
}