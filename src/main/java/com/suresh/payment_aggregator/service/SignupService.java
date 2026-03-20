package com.suresh.payment_aggregator.service;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.suresh.payment_aggregator.entity.AuthUsers;
import com.suresh.payment_aggregator.repository.AuthUsersRepository;
import com.suresh.payment_aggregator.security.AuthTokenService;

import jakarta.mail.MessagingException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Service
public class SignupService {
    @Autowired
    private OtpService otpService;
    @Autowired
    private EmailService emailService;
    @Autowired
    private AuthTokenService tokenService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private AuthUsersRepository authUsersRepository;

    // Otp
    public boolean otpsend(HttpSession session) throws MessagingException, IOException {
        if (!otpService.canOtpSend(session))
            return false;
        AuthUsers user = (AuthUsers) session.getAttribute("signupUser");
        emailService.signupOtpSend(user.getEmail());
        return true;
    }

    public boolean verifyOtp(HttpServletResponse response, String otp, HttpSession session) {
        AuthUsers user = (AuthUsers) session.getAttribute("signupUser");
        if (!otpService.isValidateOtp(user.getEmail(), otp, session)) {
            return false;
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        AuthUsers newUser = authUsersRepository.save(user);
        tokenService.generateAccessToken(response, newUser.getId(), "MERCHANT", null);
        session.invalidate();
        return true;
    }    
}
