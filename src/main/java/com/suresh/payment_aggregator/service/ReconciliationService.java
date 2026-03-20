package com.suresh.payment_aggregator.service;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.suresh.payment_aggregator.dto.ReconCsvRow;
import com.suresh.payment_aggregator.dto.SettlementDecisionDTO;
import com.suresh.payment_aggregator.entity.ChannelBalance;
import com.suresh.payment_aggregator.entity.Ledger;
import com.suresh.payment_aggregator.entity.NodalStatementMaster;
import com.suresh.payment_aggregator.entity.Order;
import com.suresh.payment_aggregator.entity.Payment;
import com.suresh.payment_aggregator.entity.Reconciliation;
import com.suresh.payment_aggregator.entity.ReconciliationBatch;
import com.suresh.payment_aggregator.entity.Refund;
import com.suresh.payment_aggregator.enums.LedgerAccountType;
import com.suresh.payment_aggregator.enums.LedgerEntryType;
import com.suresh.payment_aggregator.enums.LedgerFundStatus;
import com.suresh.payment_aggregator.enums.LedgerReferenceType;
import com.suresh.payment_aggregator.enums.LedgerStatus;
import com.suresh.payment_aggregator.enums.NodalStatementStatus;
import com.suresh.payment_aggregator.enums.OrderStatus;
import com.suresh.payment_aggregator.enums.PaymentReconStatus;
import com.suresh.payment_aggregator.enums.PaymentStatus;
import com.suresh.payment_aggregator.enums.ReconBatchStatus;
import com.suresh.payment_aggregator.enums.ReconciliationStatus;
import com.suresh.payment_aggregator.enums.RefundStatus;
import com.suresh.payment_aggregator.enums.RefundType;
import com.suresh.payment_aggregator.enums.SettlementState;
import com.suresh.payment_aggregator.enums.TxnType;
import com.suresh.payment_aggregator.exception.BusinessException;
import com.suresh.payment_aggregator.exception.ErrorCode;
import com.suresh.payment_aggregator.repository.ChannelBalanceRepository;
import com.suresh.payment_aggregator.repository.LedgerRepository;
import com.suresh.payment_aggregator.repository.NodalStatementMasterRepository;
import com.suresh.payment_aggregator.repository.PaymentRepository;
import com.suresh.payment_aggregator.repository.ReconciliationBatchRepository;
import com.suresh.payment_aggregator.repository.ReconciliationRepository;
import com.suresh.payment_aggregator.repository.RefundRepository;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

@Service
public class ReconciliationService {
    @Autowired
    private PaymentRepository paymentRepository;
    @Autowired
    private ReconciliationBatchRepository batchRepository;
    @Autowired
    private ReconciliationRepository reconRepository;
    @Autowired
    private NodalStatementMasterRepository nodalStatementMasterRepository;
    @Autowired
    private ChannelBalanceRepository channelBalanceRepository;
    @Autowired
    private RefundRepository refundRepository;
    @Autowired
    private LedgerRepository ledgerRepository;
    @Autowired
    private LedgerService ledgerService;

    // create Batch Ref
    private String createBatchRef(ReconciliationBatch batch) {
        List<String> existingRefs = batchRepository
                .findByChannelAndSettlementDate(batch.getChannel(), batch.getSettlementDate()).stream()
                .map(ReconciliationBatch::getBatchRef).toList();
        String baseRef = String.format("RB_%s_%s", batch.getChannel().getChannelName(), batch.getSettlementDate());
        if (!existingRefs.contains(baseRef))
            return baseRef;
        int num = 2;
        while (true) {
            String candidate = baseRef + "_" + num;
            if (!existingRefs.contains(candidate))
                return candidate;
            num++;
        }
    }

    // Nodal Statement Ref
    private String createStateMentRef(NodalStatementMaster statement) {
        List<String> existingRefs = nodalStatementMasterRepository
                .findByChannelAndNodalDate(statement.getChannel(), LocalDate.now()).stream()
                .map(NodalStatementMaster::getStatementRef).toList();

        String baseRef = String.format("NS_%s_%s", statement.getChannel().getChannelName(), statement.getNodalDate());

        if (!existingRefs.contains(baseRef))
            return baseRef;
        int num = 2;
        while (true) {
            String candidate = baseRef + "_" + num;
            if (!existingRefs.contains(candidate))
                return candidate;
            num++;
        }
    }

    private void isValidCSV(MultipartFile file) {
        if (file.isEmpty())
            throw new BusinessException(ErrorCode.CSV_FILE_NOT_FOUND, "Enter CSV FIle");
        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.toLowerCase().endsWith(".csv"))
            throw new BusinessException(ErrorCode.CSV_FILE_ALLOWED, "Only CSV file Allowed");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    private void markBatchFailed(ReconciliationBatch batch) {
        batch.setBatchStatus(ReconBatchStatus.FAILED);
        batch.setCompletedAt(LocalDateTime.now());
        batchRepository.save(batch);
    }

    private TxnType txnType(String value) {
        if (value == null)
            throw new BusinessException(ErrorCode.TXN_TYPE_NOT_FOUND, "Transaction type can't be null.");

        if ("CREDIT".equalsIgnoreCase(value) || "CREDITED".equalsIgnoreCase(value) || "CR".equalsIgnoreCase(value))
            return TxnType.CREDIT;
        else if ("DEBIT".equalsIgnoreCase(value) || "DEBITED".equalsIgnoreCase(value) || "DR".equalsIgnoreCase(value))
            return TxnType.DEBIT;
        else
            throw new BusinessException(ErrorCode.TXN_TYPE_NOT_FOUND, "Transaction type invalid.");
    }

    // Upload Nodal Statement Master Data
    @Transactional
    public void uploadNodalSatement(MultipartFile file, NodalStatementMaster nodalStatement) {
        isValidCSV(file);

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            CSVFormat format = CSVFormat.Builder.create()
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .setIgnoreHeaderCase(true)
                    .setTrim(true)
                    .build();
            CSVParser parser = new CSVParser(reader, format);
            Map<String, Integer> headers = parser.getHeaderMap();
            if (!headers.keySet().containsAll(List.of("txnRefNumber", "amount", "status")))
                throw new BusinessException(ErrorCode.FILE_HEADER_NOT_INVALID, "Header Invalid");

            for (CSVRecord record : parser) {
                NodalStatementMaster statement = new NodalStatementMaster();

                String amt = record.get("amount");
                statement.setAmount((amt == null || amt.isBlank()) ? BigDecimal.ZERO : new BigDecimal(amt.trim()));
                NodalStatementMaster nodal = nodalStatementMasterRepository
                        .findByTxnRefNumber(record.get("txnRefNumber")).orElse(null);
                if (nodal != null)
                    continue;

                String status = record.get("status").toUpperCase();
                if ("CR".equals(status))
                    statement.setStatus(NodalStatementStatus.CREDIT);
                else if ("DB".equals(status))
                    statement.setStatus(NodalStatementStatus.DEBIT);
                else
                    throw new BusinessException(ErrorCode.INAVLID_CSV_STATUS, "Invalid status in CSV:" + status);
                statement.setTxnRefNumber(record.get("txnRefNumber"));
                statement.setChannel(nodalStatement.getChannel());
                statement.setSettleAmount(BigDecimal.ZERO);
                statement.setDescription(nodalStatement.getDescription());
                statement.setNodalDate(nodalStatement.getNodalDate());
                statement.setStatementRef(createStateMentRef(nodalStatement));
                statement.setSettlementState(SettlementState.UNSETTLED);
                nodalStatementMasterRepository.save(statement);
            }
        } catch (Exception exp) {
            throw new BusinessException(ErrorCode.NODAL_STATEMENT_UPLOAD_FAILED, "CSV processing failed");
        }
    }

    // Create New Batch
    private ReconciliationBatch createNewBatch(MultipartFile file, ReconciliationBatch batch) {
        isValidCSV(file);
        String fileName = file.getOriginalFilename();
        if (batchRepository.existsByFileName(fileName)) {
            if (!batchRepository.existsByFileNameAndBatchStatus(fileName, ReconBatchStatus.FAILED))
                throw new BusinessException(ErrorCode.DUPLICATE_CSV_FILE, "File already uploaded.");
        }
        if (batchRepository.existsByChannelAndSettlementDate(batch.getChannel(), batch.getSettlementDate())) {
            if (!batchRepository.existsByChannelAndSettlementDateAndBatchStatus(batch.getChannel(),
                    batch.getSettlementDate(), ReconBatchStatus.FAILED)) {
                throw new BusinessException(ErrorCode.DUPLICATE_CSV_FILE, "Data alerady Inserted on this day.");
            }
        }
        batch.setFileName(fileName);
        batch.setBatchStatus(ReconBatchStatus.IN_PROGRESS);
        batch.setBatchRef(createBatchRef(batch));
        return batchRepository.save(batch);
    }

    // Read Csv File
    private List<ReconCsvRow> readReconCsvFile(MultipartFile file, ReconciliationBatch batch) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
                CSVParser parser = CSVFormat.DEFAULT
                        .builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .setIgnoreHeaderCase(true)
                        .setTrim(true)
                        .build()
                        .parse(reader)) {
            Map<String, Integer> headers = parser.getHeaderMap();

            if (!headers.containsKey("amount"))
                throw new BusinessException(ErrorCode.AMOUNT_COLUMN_NOT_FOUND, "amount column missing");
            if (!headers.containsKey("status"))
                throw new BusinessException(ErrorCode.STATUS_COLUMN_NOT_FOUND, "status column missing");
            if (!(headers.containsKey("txn_id")
                    || headers.containsKey("transaction_id")
                    || headers.containsKey("utr")))
                throw new BusinessException(ErrorCode.TXN_ID_NOT_FOUND, "txn_id / utr column missing");
            if (!headers.containsKey("txn_type"))
                throw new BusinessException(null, "txn_type missing");

            List<ReconCsvRow> list = new ArrayList<>();
            for (CSVRecord record : parser) {
                ReconCsvRow row = new ReconCsvRow();

                String amt = record.get("amount");
                if (amt == null || amt.isBlank())
                    row.setAmount(BigDecimal.ZERO);
                else
                    row.setAmount(new BigDecimal(amt.trim()));

                row.setStatus(record.get("status"));
                row.setTxnType(record.get("txn_type"));
                row.setTxnId(headers.containsKey("txn_id") ? record.get("txn_id")
                        : headers.containsKey("transaction_id") ? record.get("transaction_id")
                                : record.get("utr"));

                if (headers.containsKey("order_ref"))
                    row.setOrderId(record.get("order_ref"));
                list.add(row);
            }
            return list;

        } catch (Exception exp) {
            markBatchFailed(batch);
            throw new BusinessException(ErrorCode.CSV_READ_FAILED, "Invalid Data in CSV File.");
        }
    }

    @Transactional
    public void uploadReconciliationData(MultipartFile file, ReconciliationBatch reconBatch) throws IOException {
        ReconciliationBatch batch = createNewBatch(file, reconBatch);
        List<ReconCsvRow> list = readReconCsvFile(file, batch);

        List<Reconciliation> reconList = new ArrayList<>();
        Set<Payment> paymentSet = new HashSet<>();
        Long totalRecords = 0L;
        Long matchedCount = 0L;
        Long bankOnlyCount = 0L;
        Long amountMismatchCount = 0L;
        Long statusMismatchCount = 0L;
        Long duplicateCount = 0L;
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal matchAmount = BigDecimal.ZERO;
        BigDecimal refundAmount = BigDecimal.ZERO;

        try {
            Set<String> processedTxn = new HashSet<>();
            List<String> txnIds = list.stream().map(ReconCsvRow::getTxnId).filter(Objects::nonNull).distinct().toList();

            Map<String, Payment> paymentMap = paymentRepository.findAllByProviderReferenceIn(txnIds).stream()
                    .collect(Collectors.toMap(Payment::getProviderReference, Function.identity(), (p1, p2) -> p1));
            Set<String> matchedTxnIds = reconRepository.findMatchedTxnIds(ReconciliationStatus.MATCH, txnIds);

            for (ReconCsvRow csv : list) {
                // Duplicate in same Table
                if (!processedTxn.add(csv.getTxnId()))
                    continue;

                totalRecords++;
                BigDecimal csvAmount = csv.getAmount() == null ? BigDecimal.ZERO : csv.getAmount();
                boolean systemSuccess = false;

                Reconciliation recon = new Reconciliation();
                recon.setReconBatch(batch);
                recon.setTxnId(csv.getTxnId());
                recon.setReconAmount(csvAmount);
                recon.setSettlementDate(batch.getSettlementDate());
                recon.setSettlementState(SettlementState.UNSETTLED);
                recon.setTxnType(txnType(csv.getTxnType()));

                if (recon.getTxnType() == TxnType.CREDIT)
                    totalAmount = totalAmount.add(csvAmount);

                if (csv.getTxnId() == null || csv.getTxnId().isBlank()) {
                    recon.setStatus(ReconciliationStatus.INVALID);
                    recon.setRemarks("TxnId missing");
                    reconList.add(recon);
                    continue;
                }
                Payment payment = paymentMap.get(csv.getTxnId());
                // Bank Only
                if (payment == null && recon.getTxnType() == TxnType.CREDIT) {
                    recon.setStatus(ReconciliationStatus.BANK_ONLY);
                    recon.setRemarks("Payment not found in system");
                    recon.setMerchant(null);
                    recon.setOrderRef(csv.getOrderId());
                    reconList.add(recon);
                    bankOnlyCount++;
                    continue;
                }
                if (payment != null) {
                    recon.setSystemAmount(payment.getGrossAmount());
                    recon.setMerchant(payment.getOrder().getMerchant());
                    recon.setOrderRef(payment.getOrder().getOrderRef());
                    recon.setPayment(payment);
                    systemSuccess = payment.getStatus() == PaymentStatus.CAPTURED;
                }

                // Duplicate
                boolean aleradyMatch = matchedTxnIds.contains(csv.getTxnId());
                if (aleradyMatch) {
                    recon.setStatus(ReconciliationStatus.DUPLICATE);
                    recon.setRemarks("Transaction already reconciled in earlier batch");
                    reconList.add(recon);
                    duplicateCount++;
                    continue;
                }
                boolean csvSuccess = "SUCCESS".equalsIgnoreCase(csv.getStatus());

                // Refund
                if (recon.getTxnType() == TxnType.DEBIT) {
                    Refund refund = refundRepository.findByRefundTxnId(csv.getTxnId()).orElse(null);
                    refundAmount = refundAmount.add(csvAmount);
                    if (refund != null) {
                        if (refund.getIsSettle()) {
                            recon.setStatus(ReconciliationStatus.DUPLICATE);
                            recon.setRemarks("Refund already settled.");
                            refundAmount = refundAmount.subtract(csvAmount);
                            duplicateCount++;
                        } else if (!csvSuccess) {
                            recon.setStatus(ReconciliationStatus.STATUS_MISMATCH);
                            statusMismatchCount++;
                        } else if (refund.getRefundAmount().compareTo(csvAmount) != 0) {
                            recon.setStatus(ReconciliationStatus.AMOUNT_MISMATCH);
                            amountMismatchCount++;
                        } else {
                            refund.setIsSettle(true);
                            recon.setStatus(ReconciliationStatus.MATCH);
                            recon.setRemarks("Refund success.");
                            refundRepository.save(refund);
                            matchedCount++;
                        }
                        recon.setOrderRef(refund.getOrder().getOrderRef());
                        recon.setSystemAmount(refund.getRefundAmount());
                        recon.setMerchant(refund.getMerchant());
                        recon.setPayment(refund.getPayment());
                        recon.setRefund(refund);
                    } else {
                        recon.setStatus(ReconciliationStatus.BANK_ONLY);
                        bankOnlyCount++;
                    }
                    recon.setSettlementState(SettlementState.REFUND);
                    reconList.add(recon);
                    continue;
                }

                // Status Check
                if (csv.getStatus() == null) {
                    recon.setStatus(ReconciliationStatus.INVALID);
                    recon.setRemarks("CSV status missing");
                    reconList.add(recon);
                    continue;
                }
                // Status Mismatch
                if (csvSuccess != systemSuccess) {
                    recon.setStatus(ReconciliationStatus.STATUS_MISMATCH);
                    recon.setRemarks("CSV and system payment status mismatch");

                    payment.setReconStatus(PaymentReconStatus.MISMATCHED);

                    statusMismatchCount++;
                    reconList.add(recon);
                    paymentSet.add(payment);
                    continue;
                }

                // Ammount mismatch
                if (payment.getGrossAmount().compareTo(csvAmount) != 0) {
                    recon.setStatus(ReconciliationStatus.AMOUNT_MISMATCH);
                    recon.setRemarks("Amount mismatch between CSV and system");

                    payment.setReconStatus(PaymentReconStatus.MISMATCHED);

                    reconList.add(recon);
                    paymentSet.add(payment);
                    amountMismatchCount++;
                    continue;
                }

                // Match
                matchAmount = matchAmount.add(csvAmount);
                recon.setStatus(ReconciliationStatus.MATCH);
                recon.setRemarks("Reconciliation successful");
                payment.setReconciledAt(LocalDateTime.now());
                payment.setReconStatus(PaymentReconStatus.MATCHED);

                reconList.add(recon);
                paymentSet.add(payment);
                matchedCount++;
            }
            batch.setMatchAmount(matchAmount);
            batch.setRefundAmount(refundAmount);
            batch.setBatchStatus(ReconBatchStatus.COMPLETED);
            batch.setTotalRecords(totalRecords);
            batch.setMatchedCount(matchedCount);
            batch.setBankOnlyCount(bankOnlyCount);
            batch.setAmountMismatchCount(amountMismatchCount);
            batch.setStatusMismatchCount(statusMismatchCount);
            batch.setDuplicateCount(duplicateCount);
            batch.setTotalAmount(totalAmount);
            batchRepository.save(batch);
            reconRepository.saveAll(reconList);
            paymentRepository.saveAll(paymentSet);
        } catch (Exception e) {
            markBatchFailed(batch);
            System.out.println("\n\n\nError :   " + e);
            throw new BusinessException(ErrorCode.RECON_FAILED, "Reconciliation Failed");
        }
    }

    private boolean mismatchTransaction(ReconciliationBatch batch) {
        if (batch.getTotalRecords() != batch.getMatchedCount())
            return true;
        return false;
    }

    private ReconciliationBatch separateBatch(ReconciliationBatch batch) {
        ReconciliationBatch newBatch = new ReconciliationBatch();
        String batchRef = batch.getBatchRef();
        String newRef;
        if (batchRef.contains("_SEPARATE_")) {
            int lastUnderscoreIndex = batchRef.lastIndexOf("_");
            String prefix = batchRef.substring(0, lastUnderscoreIndex + 1);

            String lastNumberStr = batchRef.substring(lastUnderscoreIndex + 1);
            long lastNum = Long.parseLong(lastNumberStr);
            long nextNum = ++lastNum;
            newRef = prefix + String.format("%02d", nextNum);
        } else
            newRef = batchRef + "_SEPARATE_01";
        newBatch.setBatchRef(newRef);
        newBatch.setBatchStatus(ReconBatchStatus.IN_PROGRESS);
        newBatch.setChannel(batch.getChannel());
        newBatch.setSettlementDate(batch.getSettlementDate());
        newBatch.setFileName("AUTO_ADJUSTMENT_SEPRATE_BATCH");
        return batchRepository.save(newBatch);
    }

    private void separateNodalStatement(NodalStatementMaster statement, BigDecimal amount) {
        NodalStatementMaster newStatementMaster = new NodalStatementMaster();
        String statementRef = statement.getStatementRef();
        String newStatementRef;
        if (statementRef.contains("_SEPARATE_")) {
            int lastUnderscoreIndex = statementRef.lastIndexOf("_");
            String prefix = statementRef.substring(0, lastUnderscoreIndex + 1);

            String lastNumberStr = statementRef.substring(lastUnderscoreIndex + 1);
            long lastNum = Long.parseLong(lastNumberStr);
            long nextNum = ++lastNum;
            newStatementRef = prefix + String.format("%02d", nextNum);
        } else
            newStatementRef = statementRef + "_SEPARATE_01";
        newStatementMaster.setSettlementState(SettlementState.UNSETTLED);
        newStatementMaster.setStatementRef(newStatementRef);
        newStatementMaster.setSettleAmount(BigDecimal.ZERO);
        newStatementMaster.setChannel(statement.getChannel());
        newStatementMaster.setNodalDate(statement.getNodalDate());
        newStatementMaster.setStatus(statement.getStatus());
        newStatementMaster.setTxnRefNumber(statement.getTxnRefNumber());
        newStatementMaster.setAmount(amount);
        newStatementMaster.setDescription("Separate nodal statement create from " + statementRef);
        nodalStatementMasterRepository.save(newStatementMaster);
    }

    private void updateChannelBalanceForBatch(ReconciliationBatch batch) {
        if (batch.getBatchRef().contains("_SEPARATE_"))
            return;
        BigDecimal batchCredit = batch.getTotalAmount();
        BigDecimal batchRefund = batch.getRefundAmount();
        BigDecimal totalCredit = BigDecimal.ZERO;
        BigDecimal refundAdjust = BigDecimal.ZERO;
        BigDecimal excessAmount = BigDecimal.ZERO;
        BigDecimal pendingAmount = BigDecimal.ZERO;
        ChannelBalance lastBalance = channelBalanceRepository
                .findTopByChannelOrderByCreatedAtDesc(batch.getChannel()).orElse(null);
        ChannelBalance batchDayBalance = channelBalanceRepository
                .findByChannelAndBalanceDate(batch.getChannel(), batch.getSettlementDate()).orElse(null);
        if (lastBalance != null) {
            excessAmount = lastBalance.getExcessAmount();
            pendingAmount = lastBalance.getPendingAmount();
        }
        if (batchDayBalance != null) {
            totalCredit = batchDayBalance.getTotalCredit();
            refundAdjust = batchDayBalance.getRefundAdjusted();
        } else {
            batchDayBalance = new ChannelBalance();
            batchDayBalance.setChannel(batch.getChannel());
            batchDayBalance.setBalanceDate(batch.getSettlementDate());
            batchDayBalance.setTotalReceived(BigDecimal.ZERO);

        }
        BigDecimal systemAmount = batchCredit.subtract(batchRefund);
        BigDecimal difference;
        if (excessAmount.signum() > 0) {
            difference = excessAmount.subtract(systemAmount);
            if (difference.signum() >= 0)
                excessAmount = difference;
            else {
                excessAmount = BigDecimal.ZERO;
                pendingAmount = pendingAmount.add(difference.abs());
            }
        } else {
            difference = pendingAmount.add(systemAmount);
            if (difference.signum() > 0) {
                pendingAmount = difference;
            } else {
                pendingAmount = BigDecimal.ZERO;
                excessAmount = difference.abs();
            }
        }
        batchDayBalance.setExcessAmount(excessAmount);
        batchDayBalance.setPendingAmount(pendingAmount);

        batchDayBalance.setRefundAdjusted(refundAdjust.add(batchRefund));
        batchDayBalance.setTotalCredit(totalCredit.add(batchCredit));
        channelBalanceRepository.save(batchDayBalance);
    }

    private void updateChannelBalanceForStatement(NodalStatementMaster statement) {
        if (statement.getStatementRef().contains("_SEPARATE_"))
            return;
        BigDecimal statementReceive = statement.getAmount();
        BigDecimal totalReceive = BigDecimal.ZERO;
        BigDecimal excessAmount = BigDecimal.ZERO;
        BigDecimal pendingAmount = BigDecimal.ZERO;
        ChannelBalance lastBalance = channelBalanceRepository
                .findTopByChannelOrderByCreatedAtDesc(statement.getChannel()).orElse(null);
        ChannelBalance statementDayBalance = channelBalanceRepository
                .findByChannelAndBalanceDate(statement.getChannel(), statement.getNodalDate()).orElse(null);
        if (lastBalance != null) {
            excessAmount = lastBalance.getExcessAmount();
            pendingAmount = lastBalance.getPendingAmount();
        }
        if (statementDayBalance != null)
            totalReceive = statementDayBalance.getTotalReceived();
        else {
            statementDayBalance = new ChannelBalance();
            statementDayBalance.setChannel(statement.getChannel());
            statementDayBalance.setBalanceDate(statement.getNodalDate());
            statementDayBalance.setTotalCredit(BigDecimal.ZERO);
            statementDayBalance.setRefundAdjusted(BigDecimal.ZERO);
        }
        if (pendingAmount.signum() > 0) {
            BigDecimal difference = statementReceive.subtract(pendingAmount);
            if (difference.signum() >= 0) {
                excessAmount = difference;
                pendingAmount = BigDecimal.ZERO;
            } else {
                pendingAmount = difference.abs();
            }
        } else {
            excessAmount = excessAmount.add(statementReceive);
        }
        totalReceive = totalReceive.add(statementReceive);
        statementDayBalance.setExcessAmount(excessAmount);
        statementDayBalance.setPendingAmount(pendingAmount);
        statementDayBalance.setTotalReceived(totalReceive);
        channelBalanceRepository.save(statementDayBalance);
    }

    // Reconed
    @Transactional
    public void processReconciliationBatch(Long batchId, Long statementId) {
        ReconciliationBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BATCH_NOT_FOUND_FOR_RECON, "Batch not found."));
        NodalStatementMaster statement = nodalStatementMasterRepository.findById(statementId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STATEMENT_NOT_FOUND, "Nodal statement not found."));

        if (batch.getMatchedCount() <= 0)
            throw new BusinessException(ErrorCode.MATCH_TRANSACTION_NOT_FOUND, "No matched transactions in batch");

        if (batch.getChannel().getChannelId() != statement.getChannel().getChannelId())
            throw new BusinessException(ErrorCode.DIFFERENT_CHANNEL,
                    "Batch and nodal statement belong to different channels");
        if (statement.getSettlementState() == SettlementState.SETTLED
                || statement.getSettlementState() == SettlementState.READY)
            throw new BusinessException(ErrorCode.ALREADY_SETTLED,
                    "Nodal Statement already settled or ready for settled.");
        if (batch.getBatchStatus() == ReconBatchStatus.RECONCILED
                || batch.getBatchStatus() == ReconBatchStatus.SETTLE)
            throw new BusinessException(ErrorCode.ALREADY_SETTLED, "Batch already settled or ready for settle");

        List<Reconciliation> separateList = new ArrayList<>();
        List<Reconciliation> settleReconList = new ArrayList<>();

        List<Reconciliation> recon = reconRepository.findUnsettledByBatchWithPriority(batch);

        BigDecimal statementAmount = statement.getAmount();
        BigDecimal creditMatchAmount = BigDecimal.ZERO;
        BigDecimal refundAmmount = BigDecimal.ZERO;
        for (Reconciliation r : recon) {
            if (r.getTxnType() == TxnType.CREDIT) {
                creditMatchAmount = creditMatchAmount.add(r.getReconAmount());
                if (r.getStatus() == ReconciliationStatus.MATCH && creditMatchAmount.compareTo(statementAmount) <= 0) {
                    settleReconList.add(r);
                } else {
                    creditMatchAmount = creditMatchAmount.subtract(r.getReconAmount());
                    separateList.add(r);
                }
            } else if (r.getTxnType() == TxnType.DEBIT) {
                if (r.getStatus() == ReconciliationStatus.MATCH) {
                    settleReconList.add(r);
                } else {
                    separateList.add(r);
                }
            } else {
                separateList.add(r);
            }
        }
        if (settleReconList.isEmpty() && refundAmmount.compareTo(BigDecimal.ZERO) > 0)
            throw new BusinessException(ErrorCode.INSUFFICIENT_NODAL_BALANCE,
                    "Nodal balance is insufficient for settlement");

        // Create Separate Batch
        if (!separateList.isEmpty()) {
            Long matchCount = 0L;
            Long statusMismatchCount = 0L;
            Long amountMismatchCount = 0L;
            Long duplicateCount = 0L;
            Long bankOnlyCount = 0L;
            BigDecimal totalAmount = BigDecimal.ZERO;
            BigDecimal newMatchAmount = BigDecimal.ZERO;
            BigDecimal newRefundAmount = BigDecimal.ZERO;
            ReconciliationBatch newBatch = separateBatch(batch);

            for (Reconciliation r : separateList) {
                r.setReconBatch(newBatch);
                if (r.getTxnType() == TxnType.CREDIT) {
                    totalAmount = totalAmount.add(r.getReconAmount());
                    if (r.getStatus() == ReconciliationStatus.MATCH) {
                        matchCount++;
                        newMatchAmount = newMatchAmount.add(r.getReconAmount());
                    }
                    if (r.getStatus() == ReconciliationStatus.STATUS_MISMATCH)
                        statusMismatchCount++;
                    if (r.getStatus() == ReconciliationStatus.AMOUNT_MISMATCH)
                        amountMismatchCount++;
                    if (r.getStatus() == ReconciliationStatus.DUPLICATE)
                        duplicateCount++;
                    if (r.getStatus() == ReconciliationStatus.BANK_ONLY)
                        bankOnlyCount++;
                } else if (r.getTxnType() == TxnType.DEBIT) {
                    newRefundAmount = newRefundAmount.add(r.getReconAmount());
                }

            }

            reconRepository.saveAll(separateList);
            newBatch.setTotalAmount(totalAmount);
            newBatch.setMatchAmount(newMatchAmount);
            newBatch.setRefundAmount(newRefundAmount);
            newBatch.setAmountMismatchCount(amountMismatchCount);
            newBatch.setBankOnlyCount(bankOnlyCount);
            newBatch.setDuplicateCount(duplicateCount);
            newBatch.setMatchedCount(matchCount);
            newBatch.setStatusMismatchCount(statusMismatchCount);
            newBatch.setBatchStatus(ReconBatchStatus.COMPLETED);
            newBatch.setTotalRecords((long) separateList.size());
            batchRepository.save(newBatch);
        }
        reconRepository.saveAll(settleReconList);
        batch.setAmountMismatchCount(0L);
        batch.setStatusMismatchCount(0L);
        batch.setBankOnlyCount(0L);
        batch.setDuplicateCount(0L);
        batch.setMatchAmount(creditMatchAmount);
        batch.setRefundAmount(refundAmmount);
        batch.setTotalRecords((long) settleReconList.size());
        batch.setMatchedCount((long) settleReconList.size());
        batch.setBatchStatus(ReconBatchStatus.RECONCILED);
        batch.setCompletedAt(LocalDateTime.now());
        batch.setStatement(statement);
        batchRepository.save(batch);
        statement.setSettleAmount(creditMatchAmount);
        statement.setSettlementState(SettlementState.READY);
        nodalStatementMasterRepository.save(statement);

        // create Separate Nodal Statement
        if (creditMatchAmount.compareTo(statementAmount) < 0) {
            BigDecimal remaining = statementAmount.subtract(creditMatchAmount);
            separateNodalStatement(statement, remaining);
        }
        // update Channel balance
        updateChannelBalanceForBatch(batch);
        updateChannelBalanceForStatement(statement);
    }

    // unsettle batch list
    public List<SettlementDecisionDTO> findUnSettledBatch() {
        List<ReconciliationBatch> batch = batchRepository
                .findByBatchStatusOrderBySettlementDateDesc(ReconBatchStatus.RECONCILED);
        List<SettlementDecisionDTO> decisionList = new ArrayList<>();
        for (ReconciliationBatch b : batch) {
            SettlementDecisionDTO settlementDecisionDTO = new SettlementDecisionDTO();
            settlementDecisionDTO.setBatchId(b.getBatchId());
            settlementDecisionDTO.setBatchRef(b.getBatchRef());
            settlementDecisionDTO.setBatchAmount(b.getMatchAmount());
            settlementDecisionDTO.setRecords(b.getTotalRecords());
            settlementDecisionDTO.setStatus(b.getBatchStatus());
            settlementDecisionDTO.setNodalAmount(b.getStatement().getSettleAmount());
            settlementDecisionDTO.setNodalRef(b.getStatement().getStatementRef());
            settlementDecisionDTO.setSettlementDate(b.getStatement().getNodalDate());
            decisionList.add(settlementDecisionDTO);
        }
        return decisionList;
    }

    @Transactional
    public void settleBatch(Long id) {
        ReconciliationBatch batch = batchRepository.findById(id).orElseThrow(
                () -> new BusinessException(ErrorCode.BATCH_NOT_FOUND_FOR_SETTLE, "Batch not found for settlement"));
        NodalStatementMaster nodalStatement = batch.getStatement();
        if (nodalStatement == null)
            throw new BusinessException(ErrorCode.NODAL_STATEMENT_NOT_FOUND, "Nodal Statement not found");
        if (batch.getTotalRecords() != batch.getMatchedCount())
            throw new BusinessException(ErrorCode.MISMATCH_TRANSACTION, "Found some mismatch transaction.");
        if (batch.getBatchStatus() == ReconBatchStatus.SETTLE)
            throw new BusinessException(ErrorCode.BATCH_ALREADY_SETTLED, "Batch already settle.");
        if (batch.getMatchAmount().compareTo(nodalStatement.getSettleAmount()) != 0)
            throw new BusinessException(ErrorCode.AMOUNT_MISMATCH, "Amount mismatch");
        List<Reconciliation> reconciliedList = reconRepository.findByReconBatch(batch);
        List<Long> reconIds = reconciliedList.stream().map(Reconciliation::getReconId).toList();
        Set<Long> existingReconIds = new HashSet<>(
                ledgerRepository.findReconciliationIdsByReconciliation_ReconIdIn(reconIds));

        for (Reconciliation r : reconciliedList) {
            SettlementState state = r.getSettlementState();
            if (existingReconIds.contains(r.getReconId()))
                continue;
            if (r.getStatus() != ReconciliationStatus.MATCH)
                continue;
            if (state == SettlementState.SETTLED || state == SettlementState.READY)
                continue;

            Ledger nodalLastLedger = ledgerRepository
                    .findTopByAccountTypeOrderByCreatedAtDesc(LedgerAccountType.NODAL).orElse(null);
            BigDecimal nodalLastBalance = nodalLastLedger != null ? nodalLastLedger.getBalanceAfter()
                    : BigDecimal.ZERO;
            Payment payment = r.getPayment();
            Order order = payment.getOrder();
            if (r.getTxnType() == TxnType.CREDIT) {
                Refund refund = refundRepository
                        .findTopByOrderAndStatusNotOrderByRefundIdDesc(order, RefundStatus.FAILED).orElse(null);
                if (order.getStatus() == OrderStatus.REFUND && refund != null
                        && refund.getRefundType() == RefundType.FULL) {
                    // only nodal table
                    Ledger nodalLedger = new Ledger();
                    nodalLedger.setLedgerRef(ledgerService.getLedgerRef());
                    nodalLedger.setAccountType(LedgerAccountType.NODAL);
                    nodalLedger.setMerchant(r.getMerchant());
                    nodalLedger.setPayment(payment);
                    nodalLedger.setReconciliation(r);
                    nodalLedger.setType(LedgerEntryType.CREDIT);
                    nodalLedger.setReferenceType(LedgerReferenceType.PAYMENT);
                    nodalLedger.setFundStatus(LedgerFundStatus.REFUNDED);
                    nodalLedger.setStatus(LedgerStatus.REVERSED);
                    nodalLedger.setAmount(payment.getGrossAmount());
                    nodalLedger.setBalanceAfter(nodalLastBalance.add(payment.getGrossAmount()));
                    nodalLedger.setTransactionDate(r.getSettlementDate());
                    ledgerRepository.save(nodalLedger);
                } else {
                    Ledger merchantLast = ledgerRepository
                            .findTopByMerchantAndAccountTypeOrderByCreatedAtDesc(r.getMerchant(),
                                    LedgerAccountType.MERCHANT)
                            .orElse(null);
                    Ledger feeLast = ledgerRepository
                            .findTopByAccountTypeOrderByCreatedAtDesc(LedgerAccountType.FEE).orElse(null);

                    BigDecimal feeLastBalance = feeLast != null ? feeLast.getBalanceAfter() : BigDecimal.ZERO;
                    BigDecimal merchantLastBalance = merchantLast != null ? merchantLast.getBalanceAfter()
                            : BigDecimal.ZERO;
                    BigDecimal plateformFee = payment.getGstAmount().add(payment.getPlatformFee());
                    // Nodal
                    Ledger nodalLedger = new Ledger();
                    nodalLedger.setLedgerRef(ledgerService.getLedgerRef());
                    nodalLedger.setAccountType(LedgerAccountType.NODAL);
                    nodalLedger.setMerchant(r.getMerchant());
                    nodalLedger.setPayment(r.getPayment());
                    nodalLedger.setReconciliation(r);
                    nodalLedger.setType(LedgerEntryType.CREDIT);
                    nodalLedger.setReferenceType(LedgerReferenceType.PAYMENT);
                    nodalLedger.setFundStatus(LedgerFundStatus.AVAILABLE);
                    nodalLedger.setStatus(LedgerStatus.SUCCESS);
                    nodalLedger.setAmount(payment.getGrossAmount());
                    nodalLedger.setBalanceAfter(nodalLastBalance.add(payment.getGrossAmount()));
                    nodalLedger.setTransactionDate(r.getSettlementDate());
                    ledgerRepository.save(nodalLedger);

                    // Plateform fee
                    Ledger feeLedger = new Ledger();
                    feeLedger.setLedgerRef(ledgerService.getLedgerRef());
                    feeLedger.setAccountType(LedgerAccountType.FEE);
                    feeLedger.setMerchant(r.getMerchant());
                    feeLedger.setPayment(r.getPayment());
                    feeLedger.setReconciliation(r);
                    feeLedger.setType(LedgerEntryType.CREDIT);
                    feeLedger.setReferenceType(LedgerReferenceType.PAYMENT);
                    feeLedger.setFundStatus(LedgerFundStatus.AVAILABLE);
                    feeLedger.setStatus(LedgerStatus.SUCCESS);
                    feeLedger.setAmount(plateformFee);
                    feeLedger.setBalanceAfter(feeLastBalance.add(plateformFee));
                    feeLedger.setTransactionDate(r.getSettlementDate());
                    ledgerRepository.save(feeLedger);
                    // Merchant
                    Ledger merchantLedger = new Ledger();
                    merchantLedger.setLedgerRef(ledgerService.getLedgerRef());
                    merchantLedger.setAccountType(LedgerAccountType.MERCHANT);
                    merchantLedger.setMerchant(r.getMerchant());
                    merchantLedger.setPayment(r.getPayment());
                    merchantLedger.setReconciliation(r);
                    merchantLedger.setType(LedgerEntryType.CREDIT);
                    merchantLedger.setReferenceType(LedgerReferenceType.PAYMENT);
                    merchantLedger.setFundStatus(LedgerFundStatus.AVAILABLE);
                    merchantLedger.setStatus(LedgerStatus.SUCCESS);
                    merchantLedger.setAmount(payment.getNetAmount());
                    merchantLedger.setBalanceAfter(merchantLastBalance.add(payment.getNetAmount()));
                    merchantLedger.setTransactionDate(r.getSettlementDate());
                    ledgerRepository.save(merchantLedger);
                }
            } else {
                // nodal tablse update
                Ledger nodalLedger = new Ledger();
                nodalLedger.setLedgerRef(ledgerService.getLedgerRef());
                nodalLedger.setAccountType(LedgerAccountType.NODAL);
                nodalLedger.setMerchant(r.getMerchant());
                nodalLedger.setPayment(payment);
                nodalLedger.setReconciliation(r);
                nodalLedger.setType(LedgerEntryType.DEBIT);
                nodalLedger.setReferenceType(LedgerReferenceType.REFUND);
                nodalLedger.setFundStatus(LedgerFundStatus.REFUNDED);
                nodalLedger.setStatus(LedgerStatus.SUCCESS);
                nodalLedger.setAmount(r.getReconAmount());
                nodalLedger.setBalanceAfter(nodalLastBalance.subtract(r.getReconAmount()));
                nodalLedger.setTransactionDate(r.getSettlementDate());
                ledgerRepository.save(nodalLedger);
            }
            r.setSettlementState(SettlementState.SETTLED);
            batch.setBatchStatus(ReconBatchStatus.SETTLE);
            batchRepository.save(batch);
            reconRepository.save(r);
        }

    }

    public void rejectForSettle(Long id) {
        ReconciliationBatch batch = batchRepository.findById(id).orElseThrow(
                () -> new BusinessException(ErrorCode.BATCH_NOT_FOUND_FOR_SETTLE, "Batch not found for settlement"));
        batch.setBatchStatus(ReconBatchStatus.SETTLEMENT_REJECTED);
        batchRepository.save(batch);
    }
}