package com.suresh.payment_aggregator.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.suresh.payment_aggregator.dto.BatchListDTO;
import com.suresh.payment_aggregator.dto.MerchantDetailsDTO;
import com.suresh.payment_aggregator.dto.MerchantListDTO;
import com.suresh.payment_aggregator.dto.MerchantRejectDTO;
import com.suresh.payment_aggregator.dto.OrderDetailDTO;
import com.suresh.payment_aggregator.dto.OrderListDTO;
import com.suresh.payment_aggregator.dto.PaymentDetailDTO;
import com.suresh.payment_aggregator.dto.PaymentListDTO;
import com.suresh.payment_aggregator.dto.ReconListDTO;
import com.suresh.payment_aggregator.dto.RefundListDTO;
import com.suresh.payment_aggregator.entity.Merchant;
import com.suresh.payment_aggregator.enums.CommissionType;
import com.suresh.payment_aggregator.enums.MerchantStatus;
import com.suresh.payment_aggregator.enums.OrderStatus;
import com.suresh.payment_aggregator.enums.ReconBatchStatus;
import com.suresh.payment_aggregator.enums.SettlementCycle;
import com.suresh.payment_aggregator.enums.Status;
import com.suresh.payment_aggregator.service.ReconciliationService;
import com.suresh.payment_aggregator.service.TransactionService;

import com.suresh.payment_aggregator.service.MerchantService;
import com.suresh.payment_aggregator.service.OrderService;

@Controller
@RequestMapping("/admin")
public class AdminController {
    @Autowired
    private MerchantService merchantService;
    @Autowired
    private ReconciliationService reconciliationService;
    @Autowired
    private TransactionService transactionService;
    @Autowired
    private OrderService orderService;

    @GetMapping("/dashboard")
    public String adminDashbord() {
        return "admin/dashboard";
    }

    @GetMapping("/viewMerchant")
    public String merchant(@RequestParam(value = "status", required = false) Status status, Model model) {
        List<MerchantListDTO> merchants = merchantService.getMerchantList(status);
        model.addAttribute("merchants", merchants);
        model.addAttribute("status", Status.values());
        model.addAttribute("currentStatus", status);
        return "admin/merchant/merchant-list";
    }

    @GetMapping("/merchant/details")
    public String merchantDetails(@RequestParam Long id, Model model) {
        MerchantDetailsDTO detailsDTO = merchantService.getMerchantDetails(id);
        CommissionType.values();
        model.addAttribute("commissionType", CommissionType.values());
        model.addAttribute("settlementCycle", SettlementCycle.values());
        model.addAttribute("merchant", detailsDTO);
        return "admin/merchant/merchant-details";
    }

    // KYC
    @GetMapping("/merchant/kyc/verify")
    public String merchantKycVerify(@RequestParam Long id) {
        merchantService.updateKycStatus(id, Status.VERIFIED, null);
        ;
        return "redirect:/admin/merchant/details?id=" + id;
    }

    @PostMapping("/merchant/kyc/reject")
    public String merchantKycReject(@ModelAttribute MerchantRejectDTO rejectDTO) {
        merchantService.updateKycStatus(rejectDTO.getMerchantId(), Status.REJECTED, rejectDTO.getRejectionReason());
        return "redirect:/admin/merchant/details?id=" + rejectDTO.getMerchantId();
    }

    // Bank
    @GetMapping("/merchant/bank/verify")
    public String merchantBankVerify(@RequestParam Long id) {
        merchantService.updateBankStatus(id, Status.VERIFIED, null);
        return "redirect:/admin/merchant/details?id=" + id;
    }

    @PostMapping("/merchant/bank/reject")
    public String merchantBankReject(@ModelAttribute MerchantRejectDTO rejectDTO) {
        merchantService.updateBankStatus(rejectDTO.getMerchantId(), Status.REJECTED, rejectDTO.getRejectionReason());
        return "redirect:/admin/merchant/details?id=" + rejectDTO.getMerchantId();
    }

    @PostMapping("/merchant/verify")
    public String merchentVerify(@ModelAttribute Merchant merchant, @RequestParam Long id) {
        merchantService.verifyMerchant(merchant, id);
        return "redirect:/admin/viewMerchant";
    }

    @PostMapping("/merchant/reject")
    public String merchantReject(@ModelAttribute MerchantRejectDTO rejectDTO) {
        if (rejectDTO.getMerchantId() != null)
            merchantService.rejectMerchant(rejectDTO);
        return "redirect:/admin/viewMerchant";
    }

    @GetMapping("/merchant/active")
    public String merchantActive(@RequestParam Long id) {
        merchantService.updateMerchantStatus(id, MerchantStatus.ACTIVE, null);
        return "redirect:/admin/merchant/details?id=" + id;
    }

    @PostMapping("/merchant/suspend")
    public String merchantSuspend(@ModelAttribute MerchantRejectDTO rejectDTO) {
        if (rejectDTO.getMerchantId() == null)
            return "redirect:/admin/viewMerchant";
        merchantService.updateMerchantStatus(rejectDTO.getMerchantId(), MerchantStatus.SUSPENDED,
                rejectDTO.getRejectionReason());
        return "redirect:/admin/merchant/details?id=" + rejectDTO.getMerchantId();
    }

    @PostMapping("/merchant/block")
    public String merchantBlock(@ModelAttribute MerchantRejectDTO rejectDTO) {
        if (rejectDTO.getMerchantId() == null)
            return "redirect:/admin/viewMerchant";
        merchantService.updateMerchantStatus(rejectDTO.getMerchantId(), MerchantStatus.BLOCKED,
                rejectDTO.getRejectionReason());
        return "redirect:/admin/merchant/details?id=" + rejectDTO.getMerchantId();
    }

    // transaction
    // Order
    @GetMapping("/order")
    public String order(@RequestParam(value = "date", required = false) LocalDate date,
            @RequestParam(value = "status", required = false) OrderStatus status,
            @RequestParam(value = "step", required = false) String step, Model model) {
        date = transactionService.transactionDate(date, step);
        List<OrderListDTO> order = orderService.findOrder(date, status);
        model.addAttribute("order", order);
        model.addAttribute("status", OrderStatus.values());
        model.addAttribute("currentStatus", status);
        model.addAttribute("date", date);
        return "admin/transaction/order-List";
    }

    // All Payment
    @GetMapping("/transaction/payment")
    public String allPayment(@RequestParam(value = "date", required = false) LocalDate date,
            @RequestParam(value = "step", required = false) String step, Model model) {
        date = transactionService.transactionDate(date, step);
        List<PaymentListDTO> payments = transactionService.findPayment(date);
        model.addAttribute("date", date);
        model.addAttribute("payments", payments);
        return "admin/transaction/payment-list";
    }

    // Batch
    @GetMapping("/transaction/batches")
    public String allBatchTransaction(@RequestParam(value = "date", required = false) LocalDate date,
            @RequestParam(value = "status", required = false) ReconBatchStatus status,
            @RequestParam(value = "step", required = false) String step, Model model) {
        date = transactionService.transactionMonth(date, step);

        List<BatchListDTO> batches = transactionService.findBatch(date, status);
        model.addAttribute("batches", batches);
        model.addAttribute("status", ReconBatchStatus.values());
        model.addAttribute("currentStatus", status);
        model.addAttribute("date", date);
        return "admin/transaction/batch-list";
    }

    // Recon
    @GetMapping("/transaction/recon")
    public String reconTransaction(@RequestParam(value = "batch", required = false) Long batch,
            @RequestParam(value = "date", required = false) LocalDate date,
            @RequestParam(value = "step", required = false) String step,
            @RequestParam(value = "status", required = false) Boolean status, Model model) {
        date = transactionService.transactionDate(date, step);
        List<ReconListDTO> recon = transactionService.findReconcieldTransaction(batch, date, status);
        model.addAttribute("recon", recon);
        model.addAttribute("date", date);
        model.addAttribute("batch", batch);
        model.addAttribute("status", status);
        return "admin/transaction/reconciliation-list";
    }

    @GetMapping("/transaction/paymentDetail")
    public String paymentDetails(@RequestParam Long id, Model model) {
        PaymentDetailDTO paymentDetail = transactionService.paymentDetail(id);
        model.addAttribute("payment", paymentDetail);
        return "admin/transaction/payment-detail";
    }

    @GetMapping("/transaction/refund")
    public String refund(@RequestParam(value = "date", required = false) LocalDate date,
            @RequestParam(value = "step", required = false) String step, Model model) {
        date = transactionService.transactionDate(date, step);
        List<RefundListDTO> refund = transactionService.findRefundTransaction(date);
        model.addAttribute("date", date);
        model.addAttribute("refunds", refund);
        return "admin/transaction/refund-List";
    }

    @GetMapping("/order/detail")
    public String orderDetail(@RequestParam Long id, Model model) {
        OrderDetailDTO orderDetail = transactionService.orderDetail(id);
        model.addAttribute("detail", orderDetail);
        return "admin/transaction/order-detail";

    }

}
