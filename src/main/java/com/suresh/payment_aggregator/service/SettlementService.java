package com.suresh.payment_aggregator.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.suresh.payment_aggregator.entity.Ledger;
import com.suresh.payment_aggregator.entity.Merchant;
import com.suresh.payment_aggregator.entity.MerchantBalance;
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
import com.suresh.payment_aggregator.enums.MerchantBalanceReferenceType;
import com.suresh.payment_aggregator.enums.MerchantStatus;
import com.suresh.payment_aggregator.enums.OrderStatus;
import com.suresh.payment_aggregator.enums.RefundStatus;
import com.suresh.payment_aggregator.enums.RefundType;
import com.suresh.payment_aggregator.enums.RefundWalletReferenceType;
import com.suresh.payment_aggregator.enums.SettlementCycle;
import com.suresh.payment_aggregator.enums.SettlementState;
import com.suresh.payment_aggregator.repository.LedgerRepository;
import com.suresh.payment_aggregator.repository.MerchantBalanceRepository;
import com.suresh.payment_aggregator.repository.MerchantRepository;
import com.suresh.payment_aggregator.repository.PaymentRepository;
import com.suresh.payment_aggregator.repository.ReconciliationRepository;
import com.suresh.payment_aggregator.repository.RefundRepository;
import com.suresh.payment_aggregator.repository.RefundWalletRepository;

import jakarta.transaction.Transactional;

@Service
public class SettlementService {
    @Autowired
    private MerchantRepository merchantRepository;
    @Autowired
    private MerchantBalanceRepository balanceRepository;
    @Autowired
    private PaymentRepository paymentRepository;
    @Autowired
    private ReconciliationRepository reconciliationRepository;
    @Autowired
    private RefundWalletRepository refundWalletRepository;
    @Autowired
    private LedgerRepository ledgerRepository;
    @Autowired
    private RefundRepository refundRepository;
    @Autowired
    private LedgerService ledgerService;

    // boolean alreadyProcessed() {
    // return false;
    // }

    private long getCycleValue(SettlementCycle cycle) {
        switch (cycle) {
            case T0:
                return 0L;
            case T1:
                return 1L;
            case T2:
                return 2L;
            case T7:
                return 7L;
        }
        return 7L;
    }

    @Transactional
    public void updateMerchantBalanceFromLedger() {
        List<Merchant> merchantList = merchantRepository.findByStatus(MerchantStatus.ACTIVE);
        List<Ledger> settleLedgers = new ArrayList<>();
        List<Payment> settlePayment = new ArrayList<>();
        List<Reconciliation> settleRecon = new ArrayList<>();

        for (Merchant merchant : merchantList) {
            SettlementCycle cycle = merchant.getSettlementCycle();
            Long dayCycle = getCycleValue(cycle);
            LocalDate today = LocalDate.now();
            LocalDate date = today.minusDays(dayCycle);

            List<Ledger> unSettleLedgers = ledgerRepository
                    .findByMerchantAndAccountTypeAndReferenceTypeAndFundStatusAndTransactionDateLessThanEqual(merchant,
                            LedgerAccountType.MERCHANT, LedgerReferenceType.PAYMENT, LedgerFundStatus.AVAILABLE, date);

            if (unSettleLedgers.isEmpty())
                continue;
            MerchantBalance prevBalanceRecord = balanceRepository.findTopByMerchantOrderByCreatedAtDesc(merchant)
                    .orElse(null);
            BigDecimal prevBalance = prevBalanceRecord != null ? prevBalanceRecord.getBalanceAfter() : BigDecimal.ZERO;
            BigDecimal creditAmount = BigDecimal.ZERO;

            for (Ledger ledger : unSettleLedgers) {
                ledger.setFundStatus(LedgerFundStatus.SETTLED);
                System.out.println("\n\\n\n Txn id : " + ledger.getLedgerRef());
                Payment payment = ledger.getPayment();
                if (payment != null) {
                    Order order = payment.getOrder();
                    if (order.getStatus() == OrderStatus.REFUND) {
                        Refund refund = refundRepository
                                .findTopByOrderAndStatusNotOrderByRefundIdDesc(order, RefundStatus.FAILED).orElse(null);
                        if (refund != null && refund.getRefundType() == RefundType.FULL) {
                            ledger.setFundStatus(LedgerFundStatus.REFUNDED);
                            settleLedgers.add(ledger);
                            continue;
                        }
                    }
                    payment.setSettled(true);
                    payment.setSettledAt(LocalDateTime.now());
                    settlePayment.add(payment);
                }
                Reconciliation recon = ledger.getReconciliation();
                recon.setSettlementState(SettlementState.SETTLED);
                creditAmount = creditAmount.add(ledger.getAmount());
                ledger.setFundStatus(LedgerFundStatus.SETTLED);

                settleRecon.add(recon);
                settleLedgers.add(ledger);

                Ledger merchantLast = ledgerRepository.findTopByMerchantOrderByCreatedAtDesc(merchant).orElse(null);
                BigDecimal merchantLastBalance = merchantLast.getBalanceAfter();

                Ledger merchantLedger = new Ledger();
                merchantLedger.setLedgerRef(ledgerService.getLedgerRef());
                merchantLedger.setAccountType(LedgerAccountType.MERCHANT);
                merchantLedger.setMerchant(merchant);
                merchantLedger.setPayment(ledger.getPayment());
                merchantLedger.setReconciliation(ledger.getReconciliation());
                merchantLedger.setType(LedgerEntryType.DEBIT);
                merchantLedger.setReferenceType(LedgerReferenceType.SETTLEMENT);
                merchantLedger.setFundStatus(LedgerFundStatus.SETTLED);
                merchantLedger.setStatus(LedgerStatus.SUCCESS);
                merchantLedger.setAmount(ledger.getAmount());
                merchantLedger.setBalanceAfter(merchantLastBalance.subtract(ledger.getAmount()));
                merchantLedger.setTransactionDate(ledger.getTransactionDate());
                ledgerRepository.save(merchantLedger);
            }
            // update merchant balance
            MerchantBalance merchantBalance = new MerchantBalance();
            merchantBalance.setMerchant(merchant);
            merchantBalance.setReferenceType(MerchantBalanceReferenceType.SETTLEMENT_CREDIT);
            merchantBalance.setType(LedgerEntryType.CREDIT);
            merchantBalance.setAmount(creditAmount);
            merchantBalance.setBalanceAfter(prevBalance.add(creditAmount));
            merchantBalance = balanceRepository.save(merchantBalance);

            // Refund Wallet Reserve
            RefundWallet prevWallet = refundWalletRepository.findTopByMerchantOrderByCreatedAtDesc(merchant)
                    .orElse(null);
            BigDecimal lastwalletAmount = prevWallet != null ? prevWallet.getBalanceAfter() : BigDecimal.ZERO;
            LocalDate prevWalletDate = prevWallet != null ? prevWallet.getCreatedAt().toLocalDate() : null;
            BigDecimal requiredReserve = merchantBalance.getBalanceAfter().multiply(new BigDecimal("0.10"));

            BigDecimal walletAmount = BigDecimal.ZERO;
            BigDecimal balanceAfter = BigDecimal.ZERO;
            LedgerEntryType type = null;
            RefundWalletReferenceType refType = null;

            LedgerEntryType merchantBalanceType = null;
            MerchantBalanceReferenceType merchantBalanceRef = null;
            BigDecimal merchantBalanceAfter = BigDecimal.ZERO;

            if (prevBalance == null || prevWalletDate != null && prevWalletDate.equals(today)) {
                walletAmount = requiredReserve;
                balanceAfter = lastwalletAmount.add(walletAmount);
                refType = RefundWalletReferenceType.REFUND_RESERVE_FUND;
                type = LedgerEntryType.CREDIT;
            } else {
                BigDecimal diff = requiredReserve.subtract(lastwalletAmount);
                walletAmount = diff.abs();
                if (diff.compareTo(BigDecimal.ZERO) == 0)
                    continue;
                else if (diff.compareTo(BigDecimal.ZERO) > 0) {
                    balanceAfter = lastwalletAmount.add(walletAmount);
                    type = LedgerEntryType.CREDIT;
                    refType = RefundWalletReferenceType.REFUND_RESERVE_FUND;
                } else {
                    balanceAfter = lastwalletAmount.subtract(walletAmount);
                    type = LedgerEntryType.DEBIT;
                    refType = RefundWalletReferenceType.RESERVE_RELEASE;
                }
            }

            RefundWallet refundbalance = new RefundWallet();
            refundbalance.setMerchant(merchant);
            refundbalance.setAmount(walletAmount);
            refundbalance.setBalanceAfter(balanceAfter);
            refundbalance.setReferenceType(refType);
            refundbalance.setType(type);
            refundWalletRepository.save(refundbalance);

            if (type == LedgerEntryType.CREDIT) {
                merchantBalanceAfter = merchantBalance.getBalanceAfter().subtract(walletAmount);
                merchantBalanceRef = MerchantBalanceReferenceType.RESERVE_TRANSFER;
                merchantBalanceType = LedgerEntryType.DEBIT;
            } else if (type == LedgerEntryType.DEBIT) {
                merchantBalanceAfter = merchantBalance.getBalanceAfter().add(walletAmount);
                merchantBalanceRef = MerchantBalanceReferenceType.RESERVE_RETURN;
                merchantBalanceType = LedgerEntryType.CREDIT;
            }

            MerchantBalance afterWalletBalance = new MerchantBalance();
            afterWalletBalance.setMerchant(merchant);
            afterWalletBalance.setReferenceType(merchantBalanceRef);
            afterWalletBalance.setType(merchantBalanceType);
            afterWalletBalance.setAmount(walletAmount);
            afterWalletBalance.setBalanceAfter(merchantBalanceAfter);
            balanceRepository.save(afterWalletBalance);

        }
        paymentRepository.saveAll(settlePayment);
        reconciliationRepository.saveAll(settleRecon);
        ledgerRepository.saveAll(settleLedgers);

    }

    public void processMerchantPayout() {
        List<Merchant> merchantList = merchantRepository.findByStatus(MerchantStatus.ACTIVE);
        List<MerchantBalance> payoutBalanceReports = new ArrayList<>();
        for (Merchant merchant : merchantList) {
            MerchantBalance merchantBalance = balanceRepository.findTopByMerchantOrderByCreatedAtDesc(merchant)
                    .orElse(null);

            if (merchantBalance == null || merchantBalance.getBalanceAfter().compareTo(BigDecimal.ZERO) <= 0)
                continue;

            // call gateway and if success then mark payout

            MerchantBalance payoutBalance = new MerchantBalance();
            payoutBalance.setMerchant(merchant);
            payoutBalance.setBalanceAfter(BigDecimal.ZERO);
            payoutBalance.setAmount(merchantBalance.getBalanceAfter());
            payoutBalance.setType(LedgerEntryType.DEBIT);
            payoutBalance.setReferenceType(MerchantBalanceReferenceType.MERCHANT_PAYOUT);
            payoutBalanceReports.add(payoutBalance);
        }
        balanceRepository.saveAll(payoutBalanceReports);
    }
}