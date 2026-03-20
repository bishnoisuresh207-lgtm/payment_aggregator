package com.suresh.payment_aggregator.controller;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.suresh.payment_aggregator.entity.*;
import com.suresh.payment_aggregator.repository.*;
import com.suresh.payment_aggregator.service.SignupService;

import jakarta.mail.MessagingException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Controller
public class SignupController {
    @Autowired
    private SignupService signupService;
    @Autowired
    private AuthUsersRepository authUsersRepository;

    // Account
    

    @PostMapping("/signup/account")
    public String newMerchant(@ModelAttribute AuthUsers user, HttpSession session, Model model) {
        if (authUsersRepository.existsByEmail(user.getEmail())) {
            model.addAttribute("error", "Email already registered");
            return "signup/newMerchant";
        }
        session.setAttribute("signupUser", user);
        return "redirect:/signup/verify";
    }

    // OTP verification
    @GetMapping("/signup/verify")
    public String emailVerification(HttpSession session, Model model) throws MessagingException, IOException {
        if (!signupService.otpsend(session)) {
            model.addAttribute("error", "You have reached OTP limit. Please try later.");
        }
        return "signup/otpVerification";
    }

    @PostMapping("/signup/verify")
    public String emailVerification(@RequestParam String otp, HttpServletResponse response, HttpSession session,
            Model model) {
        if (!signupService.verifyOtp(response, otp, session)) {
            model.addAttribute("error", "Invalid or expired OTP");
            return "signup/otpVerification";
        }
        return "redirect:/merchant/updateBusiness";
    }
   
}
