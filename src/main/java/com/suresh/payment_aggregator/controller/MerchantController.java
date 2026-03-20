package com.suresh.payment_aggregator.controller;

import java.io.FileNotFoundException;
import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.suresh.payment_aggregator.entity.MerchantBankDetails;
import com.suresh.payment_aggregator.entity.MerchantKyc;
import com.suresh.payment_aggregator.entity.MerchantOnboarding;
import com.suresh.payment_aggregator.enums.BusinessCategory;
import com.suresh.payment_aggregator.enums.BusinessType;
import com.suresh.payment_aggregator.service.MerchantService;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class MerchantController {
    @Autowired
    private MerchantService merchantService;

    @GetMapping("/merchant/dashboard")
    public String merchantDashboard(HttpServletRequest request) {
        MerchantOnboarding onboarding = merchantService.findOnboarding();
        if (onboarding == null)
            return "redirect:/merchant/updateBusiness";
        if (!merchantService.isexistsKyc(onboarding))
            return "redirect:/merchant/updateKyc";
        if (!merchantService.isexistsBankDetails(onboarding))
            return "redirect:/merchant/updateBank";
        return "merchant/dashboard";
    }

    @GetMapping("/merchant/updateBusiness")
    public String updateOnboarding(Model model) {
        model.addAttribute("businessType", BusinessType.values());
        model.addAttribute("businessCategory", BusinessCategory.values());
        model.addAttribute("onboarding", merchantService.getOnboardingForEdit());
        return "merchant/onboarding-form";
    }

    @PostMapping("/merchant/updateBusiness")
    public String updateOnboarding(@ModelAttribute MerchantOnboarding onboarding) {
        merchantService.updateBusiness(onboarding);
        return "redirect:/merchant/updateKyc";
    }

    @GetMapping("/merchant/updateKyc")
    public String updateKyc(Model model) {
        model.addAttribute("kyc", merchantService.getKycForEdit());
        return "merchant/kyc-form";
    }

    @PostMapping("/merchant/updateKyc")
    public String updateKyc(@ModelAttribute MerchantKyc kyc,
            @RequestParam(value = "aadhaarDocument") MultipartFile aadhaarDocument,
            @RequestParam(value = "panDocument") MultipartFile panDocument,
            @RequestParam(value = "gstDocument") MultipartFile gstDocument) throws FileNotFoundException, IOException {
        merchantService.updateKyc(kyc, aadhaarDocument, panDocument, gstDocument);
        return "redirect:/merchant/updateBank";
    }

    @GetMapping("/merchant/updateBank")
    public String updateBank(Model model) {
        model.addAttribute("bank", merchantService.getBankDetailsForEdit());
        return "merchant/bank-form";
    }

    @PostMapping("/merchant/updateBank")
    public String updateBank(@ModelAttribute MerchantBankDetails bank) {
        merchantService.updateBank(bank);
        return "redirect:/merchant/dashboard";
    }
}
