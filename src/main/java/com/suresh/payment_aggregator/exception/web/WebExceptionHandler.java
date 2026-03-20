package com.suresh.payment_aggregator.exception.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.suresh.payment_aggregator.exception.BusinessException;

@ControllerAdvice(annotations = Controller.class)
public class WebExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public String handleBusiness(BusinessException ex, RedirectAttributes ra) {
        switch (ex.getErrorCode()) {
            case ONBOARDING_NOT_FOUND -> {
                ra.addFlashAttribute("message", "Please complete onboarding first");
                return "redirect:/merchant/ updateBusiness";
            }
            case ONBOARDING_ALREADY_VERIFIED -> {
                ra.addFlashAttribute("message", "Profile already verified. Edit not allowed");
                return "redirect:/merchant/dashboard";
            }
            case KYC_ALREADY_VERIFIED -> {
                ra.addFlashAttribute("message",
                        "KYC already verified. Edit not allowed");
                return "redirect:/merchant/dashboard";
            }
            case KYC_DUPLICATE -> {
                ra.addFlashAttribute("message", "Aadhaar / PAN / GST already exists.");
                return "redirect:/merchant/updateKyc";
            }
            case BANK_ALREADY_VERIFIED -> {
                ra.addFlashAttribute("message",
                        "Bank details already verified. Edit not allowed");
                return "redirect:/merchant/dashboard";
            }
            case FILE_UPLOAD_FAILED, FILE_EMPTY, EXTENSION_NOT_ALLOWED -> {
                ra.addFlashAttribute("message", ex.getMessage());
                return "redirect:/merchant/updateKyc";
            }
            case CSV_FILE_NOT_FOUND,
                    CSV_FILE_ALLOWED,
                    DUPLICATE_CSV_FILE,
                    AMOUNT_COLUMN_NOT_FOUND,
                    STATUS_COLUMN_NOT_FOUND,
                    TXN_TYPE_NOT_FOUND,
                    TXN_ID_NOT_FOUND,
                    CSV_READ_FAILED,
                    RECON_FAILED,
                    FILE_HEADER_NOT_INVALID,

                    INAVLID_CSV_STATUS -> {
                ra.addFlashAttribute("message", ex.getMessage());
                return "redirect:/admin/recon/uploadRecon";
            }
            case NODAL_STATEMENT_UPLOAD_FAILED -> {
                ra.addFlashAttribute("message", ex.getMessage());
                return "redirect:/admin/recon/uploadNodalStatement";
            }
            // Recon
            case BATCH_NOT_FOUND_FOR_RECON,
                    STATEMENT_NOT_FOUND,
                    MATCH_TRANSACTION_NOT_FOUND,
                    ALREADY_SETTLED,
                    INSUFFICIENT_NODAL_BALANCE,
                    DIFFERENT_CHANNEL -> {
                ra.addFlashAttribute("message", ex.getMessage());
                return "redirect:/admin/recon/matching";
            }
            // Settle
            case BATCH_NOT_FOUND_FOR_SETTLE -> {
                ra.addFlashAttribute("message", ex.getMessage());
                return "redirect:/admin/settlement";
            }
            case NODAL_STATEMENT_NOT_FOUND,
                    BATCH_ALREADY_SETTLED,
                    MISMATCH_TRANSACTION,
                    AMOUNT_MISMATCH -> {
                // Recon aprove
                ra.addFlashAttribute("message", ex.getMessage());
                return "redirect:/admin/recon/batches";
            }
            default -> {
                ra.addFlashAttribute("message",
                        "Something went wrong. Please try again.");
                return "redirect:/admin/csv/upload"; // debug only
            }

        }
    }
}
