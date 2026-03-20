package com.suresh.payment_aggregator.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.suresh.payment_aggregator.dto.BatchListDTO;
import com.suresh.payment_aggregator.dto.OrderDetailDTO;
import com.suresh.payment_aggregator.dto.PaymentDetailDTO;
import com.suresh.payment_aggregator.dto.PaymentListDTO;
import com.suresh.payment_aggregator.dto.ReconListDTO;
import com.suresh.payment_aggregator.dto.RefundListDTO;
import com.suresh.payment_aggregator.entity.Customer;
import com.suresh.payment_aggregator.entity.Merchant;
import com.suresh.payment_aggregator.entity.Order;
import com.suresh.payment_aggregator.entity.Payment;
import com.suresh.payment_aggregator.entity.Reconciliation;
import com.suresh.payment_aggregator.entity.ReconciliationBatch;
import com.suresh.payment_aggregator.entity.Refund;
import com.suresh.payment_aggregator.enums.ReconBatchStatus;
import com.suresh.payment_aggregator.enums.ReconciliationStatus;
import com.suresh.payment_aggregator.exception.BusinessException;
import com.suresh.payment_aggregator.repository.OrderRepository;
import com.suresh.payment_aggregator.repository.PaymentRepository;
import com.suresh.payment_aggregator.repository.ReconciliationBatchRepository;
import com.suresh.payment_aggregator.repository.ReconciliationRepository;
import com.suresh.payment_aggregator.repository.RefundRepository;

@Service
public class TransactionService {
    @Autowired
    private PaymentRepository paymentRepository;
    @Autowired
    private ReconciliationBatchRepository batchRepository;
    @Autowired
    private ReconciliationRepository reconRepository;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private RefundRepository refundRepository;

    // step by Day
    public LocalDate transactionDate(LocalDate date, String step) {
        date = date != null ? date : LocalDate.now();
        if (step == null)
            return date;
        if (step.equals("next"))
            date = date.plusDays(1);
        if (step.equals("prev"))
            date = date.minusDays(1);
        if (date.isAfter(LocalDate.now()))
            date = LocalDate.now();
        return date;
    }

    // step by month
    public LocalDate transactionMonth(LocalDate date, String step) {
        date = date != null ? date : LocalDate.now();
        if (step == null)
            return date;
        if (step.equals("next"))
            date = date.plusMonths(1);
        if (step.equals("prev"))
            date = date.minusMonths(1);
        if (date.isAfter(LocalDate.now()))
            date = LocalDate.now();
        return date;
    }

    // find All System payments
    public List<PaymentListDTO> findPayment(LocalDate date) {
        List<PaymentListDTO> list = new ArrayList<>();
        date = date != null ? date : LocalDate.now();
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();
        List<Payment> payments = paymentRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(start, end);
        for (Payment payment : payments) {
            PaymentListDTO paymentDTO = new PaymentListDTO();
            paymentDTO.setPaymentId(payment.getPaymentId());
            paymentDTO.setOrderRef(payment.getOrder().getOrderRef());
            paymentDTO.setMerchantName(payment.getOrder().getMerchant().getOnboarding().getBusinessName());
            paymentDTO.setAmount(payment.getGrossAmount());
            paymentDTO.setPaymentMode(payment.getPaymentMode());
            paymentDTO.setStatus(payment.getStatus());
            paymentDTO.setReconStatus(payment.getReconStatus());
            paymentDTO.setProviderReference(payment.getProviderReference());
            paymentDTO.setSettled(payment.getSettled());
            paymentDTO.setCreatedAt(payment.getCreatedAt());
            list.add(paymentDTO);
        }
        return list;
    }

    // System payment details
    public PaymentDetailDTO paymentDetail(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new BusinessException(null, "Payment Details not found."));
        PaymentDetailDTO paymentDetail = new PaymentDetailDTO();
        paymentDetail.setPaymentId(payment.getPaymentId());
        paymentDetail.setOrderRef(payment.getOrder().getOrderRef());
        paymentDetail.setMerchantName(payment.getOrder().getMerchant().getOnboarding().getBusinessName());
        paymentDetail.setAmount(payment.getGrossAmount());
        paymentDetail.setPaymentMode(payment.getPaymentMode());
        paymentDetail.setProviderReference(payment.getProviderReference());
        paymentDetail.setGatewayOrderId(payment.getGatewayOrderId());
        paymentDetail.setFailureReason(payment.getFailureReason());
        paymentDetail.setRetryCount(payment.getRetryCount());
        payment.setCapturedAt(payment.getCapturedAt());
        paymentDetail.setReconciledAt(payment.getReconciledAt());
        paymentDetail.setSettledAt(payment.getSettledAt());
        paymentDetail.setCreatedAt(payment.getCreatedAt());
        return paymentDetail;
    }

    // All Batch
    public List<BatchListDTO> findBatch(LocalDate date, ReconBatchStatus status) {
        LocalDate firstDay = date.withDayOfMonth(1);
        LocalDate lastDay = date.withDayOfMonth(date.lengthOfMonth());
        List<ReconciliationBatch> batches = new ArrayList<>();
        if (status != null)
            batches = batchRepository.findByBatchStatusAndSettlementDateBetweenOrderBySettlementDateDesc(status,
                    firstDay, lastDay);
        else
            batches = batchRepository.findBySettlementDateBetweenOrderBySettlementDateDesc(firstDay, lastDay);

        List<BatchListDTO> batchesDTO = new ArrayList<>();
        for (ReconciliationBatch rb : batches) {
            if (rb.getBatchStatus() == ReconBatchStatus.FAILED)
                continue;
            BatchListDTO b = new BatchListDTO();
            b.setBatchId(rb.getBatchId());
            b.setBatchRef(rb.getBatchRef());
            b.setChannelName(rb.getChannel().getChannelName());
            b.setTotalRecords(rb.getTotalRecords());
            b.setMatchedCount(rb.getMatchedCount());

            Long mismatchCount = rb.getAmountMismatchCount()
                    + rb.getStatusMismatchCount()
                    + rb.getBankOnlyCount()
                    + rb.getDuplicateCount();

            b.setMismatchCount(mismatchCount);
            b.setTotalAmount(rb.getTotalAmount());
            b.setMatchAmount(rb.getMatchAmount());
            b.setBatchStatus(rb.getBatchStatus());
            b.setSettlementDate(rb.getSettlementDate());
            batchesDTO.add(b);
        }
        return batchesDTO;
    }

    // Recon transaction
    public List<ReconListDTO> findReconcieldTransaction(Long batchId, LocalDate date, Boolean match) {
        List<Reconciliation> list = new ArrayList<>();
        List<ReconciliationStatus> statusList = new ArrayList<>();
        if (match != null && match)
            statusList.add(ReconciliationStatus.MATCH);
        else if (match != null && !match) {
            statusList.add(ReconciliationStatus.AMOUNT_MISMATCH);
            statusList.add(ReconciliationStatus.BANK_ONLY);
            statusList.add(ReconciliationStatus.DUPLICATE);
            statusList.add(ReconciliationStatus.INVALID);
            statusList.add(ReconciliationStatus.MISMATCH);
            statusList.add(ReconciliationStatus.STATUS_MISMATCH);
        }

        if (batchId != null) {
            ReconciliationBatch batch = batchRepository.findById(batchId)
                    .orElseThrow(() -> new BusinessException(null, "Batch not found."));
            if (match != null)
                list = reconRepository.findByReconBatchAndStatusIn(batch, statusList);
            else
                list = reconRepository.findByReconBatch(batch);
        } else {
            LocalDateTime start = date.atStartOfDay();
            LocalDateTime end = date.plusDays(1).atStartOfDay();
            if (match == null)
                list = reconRepository.findByCreateAtBetweenOrderByCreateAtDesc(start, end);
            else
                list = reconRepository.findByCreateAtGreaterThanEqualAndCreateAtLessThanAndStatusInOrderByCreateAtDesc(
                        start, end, statusList);
        }
        List<ReconListDTO> reconlist = new ArrayList<>();
        for (Reconciliation r : list) {
            ReconListDTO recon = new ReconListDTO();
            recon.setReconId(r.getReconId());
            recon.setOrderRef(r.getOrderRef());
            recon.setTxnId(r.getTxnId());
            recon.setSystemAmount(r.getSystemAmount());
            recon.setReconAmount(r.getReconAmount());
            recon.setSettlementState(r.getSettlementState());
            recon.setStatus(r.getStatus());
            recon.setCreatedAt(r.getCreateAt());
            if (r.getMerchant() != null)
                recon.setMerchantName(r.getMerchant().getOnboarding().getBusinessName());
            reconlist.add(recon);
        }
        return reconlist;
    }

    public OrderDetailDTO orderDetail(Long id) {
        Order order = orderRepository.findById(id).orElseThrow(() -> new BusinessException(null, "Order not found."));
        OrderDetailDTO orderDetail = new OrderDetailDTO();
        // Order
        orderDetail.setOrderId(order.getOrderId());
        orderDetail.setOrderRef(order.getOrderRef());
        orderDetail.setOrderToken(order.getOrderToken());
        orderDetail.setAmount(order.getAmount());
        orderDetail.setOrderStatus(order.getStatus());
        orderDetail.setOrderCreatedAt(order.getCreatedAt());

        // Merchant
        Merchant merchant = order.getMerchant();
        if (merchant.getOnboarding() != null)
            orderDetail.setMerchantName(merchant.getOnboarding().getBusinessName());

        // Customer
        Customer customer = order.getCustomer();
        if (customer != null) {
            orderDetail.setCustomerName(customer.getName());
            orderDetail.setCustomerEmail(customer.getEmail());
            orderDetail.setCustomerMobile(customer.getMobile());
        }

        // payment
        Payment payment = paymentRepository.findByOrder(order).orElse(null);
        if (payment == null)
            return orderDetail;

        orderDetail.setPaymentId(payment.getPaymentId());
        orderDetail.setPaymentMode(payment.getPaymentMode());
        orderDetail.setPaymentStatus(payment.getStatus());
        orderDetail.setProviderReference(payment.getProviderReference());
        orderDetail.setGatewayOrderId(payment.getGatewayOrderId());
        orderDetail.setFailureReason(payment.getFailureReason());
        orderDetail.setRetryCount(payment.getRetryCount());
        orderDetail.setCapturedAt(payment.getCapturedAt());

        // Reconciliation
        List<Reconciliation> reconList = reconRepository.findByPaymentOrderByCreateAtDesc(payment);
        if (reconList.isEmpty())
            return orderDetail;
        Reconciliation recon = null;

        for (Reconciliation r : reconList) {
            if (r.getStatus() == ReconciliationStatus.MATCH) {
                recon = r;
                break;
            }
        }

        if (recon == null)
            recon = reconList.get(0);

        orderDetail.setReconId(recon.getReconId());
        orderDetail.setSystemAmount(recon.getSystemAmount());
        orderDetail.setReconAmount(recon.getReconAmount());
        orderDetail.setReconStatus(recon.getStatus());
        orderDetail.setSettlementState(recon.getSettlementState());
        orderDetail.setSettlementDate(recon.getSettlementDate());

        if (recon.getSystemAmount() != null && recon.getReconAmount() != null)
            orderDetail.setDifference(recon.getReconAmount().subtract(recon.getSystemAmount()));

        // Batch
        ReconciliationBatch batch = recon.getReconBatch();
        if (batch != null) {
            orderDetail.setBatchRef(batch.getBatchRef());
            orderDetail.setBatchStatus(batch.getBatchStatus());
        }
        return orderDetail;
    }

    public List<RefundListDTO> findRefundTransaction(LocalDate date) {
        List<RefundListDTO> refundListDTO = new ArrayList<>();
        date = date != null ? date : LocalDate.now();
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();
        List<Refund> refunds = refundRepository.findByCreatedAtBetweenOrderByCreatedAtAsc(start, end);
        for (Refund r : refunds) {
            RefundListDTO dto = new RefundListDTO();
            dto.setRefundId(r.getRefundId());
            dto.setRefundReference(r.getRefundReference());
            dto.setPaymentTxnId(r.getPaymentTxnId());
            dto.setOrderRef(r.getOrder().getOrderRef());
            dto.setRefundAmount(r.getRefundAmount());
            dto.setStatus(r.getStatus());
            dto.setRefundType(r.getRefundType());
            dto.setCreatedAt(r.getCreatedAt());
            refundListDTO.add(dto);
        }
        return refundListDTO;
    }

}
