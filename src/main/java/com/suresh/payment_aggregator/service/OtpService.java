package com.suresh.payment_aggregator.service;

import java.io.IOException;
import java.security.SecureRandom;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.suresh.payment_aggregator.entity.Otp;
import com.suresh.payment_aggregator.repository.OtpRepository;

import jakarta.mail.MessagingException;
import jakarta.servlet.http.HttpSession;

@Service
public class OtpService {
    @Autowired
    private OtpRepository otpRepository;

    public String generateOtp(String email) {
        Otp systemOtp = otpRepository.findByEmail(email);
        if (otpRepository.findByEmail(email) == null)
            systemOtp = new Otp();
        SecureRandom secureRandom = new SecureRandom();
        systemOtp.setEmail(email);
        systemOtp.setOtp(String.valueOf(100000 + secureRandom.nextInt(900000)));
        systemOtp.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        systemOtp.setVerified(false);
        otpRepository.save(systemOtp);
        System.out.println("\n\n\n\nOTP : " + systemOtp.getOtp());
        return systemOtp.getOtp();
    }

    public boolean isValidateOtp(String email, String userOtp, HttpSession session) {
        Otp systemOtp = otpRepository.findByEmail(email);
        if (systemOtp == null || systemOtp.isVerified() || systemOtp.getExpiresAt() == null
                || systemOtp.getExpiresAt().isBefore(LocalDateTime.now()))
            return false;

        if (systemOtp.getOtp() != null && userOtp.equals(systemOtp.getOtp())) {
            systemOtp.setVerified(true);
            otpRepository.save(systemOtp);
            session.setAttribute("otpVerified", true);
            session.removeAttribute("otpCount");
            return true;
        }
        return false;
    }

    public boolean canOtpSend(HttpSession session) throws MessagingException, IOException {
        Integer count = (Integer) session.getAttribute("otpCount");
        if (count == null)
            count = 0;

        if (count >= 5)
            return false;
        count++;
        session.setAttribute("otpCount", count);
        return true;
    }
}
