package com.suresh.payment_aggregator.controller;

import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.suresh.payment_aggregator.dto.LoginRequestDTO;
import com.suresh.payment_aggregator.entity.Admin;
import com.suresh.payment_aggregator.entity.AuthUsers;
import com.suresh.payment_aggregator.repository.AdminRepository;
import com.suresh.payment_aggregator.repository.AuthUsersRepository;
import com.suresh.payment_aggregator.security.AuthTokenService;
import com.suresh.payment_aggregator.service.EmailService;
import com.suresh.payment_aggregator.service.OtpService;

import jakarta.mail.MessagingException;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@Controller
public class LoginController {
    @Autowired
    private OtpService otpService;
    @Autowired
    private EmailService emailService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private AuthTokenService authTokenService;
    @Autowired
    private AuthUsersRepository authUsersRepository;
    @Autowired
    private AdminRepository adminRepository;

    @GetMapping("/")
    public String index(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken))
            return "redirect:/dashboard";

        model.addAttribute("loginRequestDTO", new LoginRequestDTO());
        return "index";
    }

    @GetMapping("/login")
    public String login(Authentication auth) {
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken))
            return "redirect:/dashboard";
        return "redirect:/logout";
    }

    @PostMapping("/login")
    public String login(@ModelAttribute @Valid LoginRequestDTO loginDto, BindingResult result, HttpSession session,
            HttpServletRequest request, HttpServletResponse response, Model model) {
        if (result.hasErrors())
            return "index";
        if (!authUsersRepository.existsByEmail(loginDto.getEmail())) {
            model.addAttribute("email", loginDto.getEmail());
            return "signup/newMerchant";
        }
        AuthUsers user = authUsersRepository.findByEmail(loginDto.getEmail());
        if (!passwordEncoder.matches(loginDto.getPassword(), user.getPassword())) {
            model.addAttribute("error", "Enter Correct Password");
            return "index";
        }
        Long id = user.getId();
        String role = user.getRole().name();
        String subRole = null;
        if (user.getRole().equals(AuthUsers.Role.ADMIN)) {
            Admin admin = adminRepository.findByAuthUsers(user);
            subRole = admin.getAdminType().name();
        }
        authTokenService.generateAccessToken(response, id, role, subRole);
        return "redirect:/dashboard";
    }
 
    @GetMapping("/dashboard")
    public String adminLogin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null
                || !auth.isAuthenticated()
                || auth instanceof AnonymousAuthenticationToken) {

            return "redirect:/login";
        }
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin)
            return "redirect:/admin/dashboard";
        return "redirect:/merchant/dashboard";
    }

    // Forgot Password
    @GetMapping("forgot")
    public String forgotPassword() {
        return "forgot/email";
    }

    @PostMapping("/forgot")
    public String forgotPassword(@RequestParam String email, HttpSession session, Model model) {
        if (!authUsersRepository.existsByEmail(email)) {
            model.addAttribute("email", email);
            model.addAttribute("error", "Please enter a valid email address");
            return "forgot/email";
        }
        session.setAttribute("email", email);
        return "redirect:/forgot/verify";
    }

    @GetMapping("/forgot/verify")
    public String verify(HttpSession session, Model model) throws MessagingException, IOException {
        String email = (String) session.getAttribute("email");
        if (email == null)
            return "forgot/email";
        if (!otpService.canOtpSend(session)) {
            model.addAttribute("error", "You have reached OTP limit. Please try later.");
            return "forgot/email";
        }
        emailService.signupOtpSend(email);
        return "forgot/otp";
    }

    @PostMapping("/forgot/verify")
    public String verify(@RequestParam String otp, HttpSession session, Model model) {
        String email = (String) session.getAttribute("email");
        if (email == null)
            return "forgot/email";
        if (!otpService.isValidateOtp(email, otp, session)) {
            model.addAttribute("error", "Invalid or expired OTP");
            return "forgot/otp";
        }
        return "forgot/password";
    }

    @PostMapping("/forgot/password")
    public String forgotPassword(@RequestParam String password, HttpSession session) {
        String email = (String) session.getAttribute("email");
        Boolean otpVerified = (Boolean) session.getAttribute("otpVerified");
        if (email == null || otpVerified == null || !otpVerified)
            return "forgot/email";
        AuthUsers user = authUsersRepository.findByEmail(email);
        if (user != null) {
            user.setPassword(passwordEncoder.encode(password));
            authUsersRepository.save(user);
        }
        session.removeAttribute("otpVerified");
        return "redirect:/";
    }

    @GetMapping("/signup/account")
    public String signUp() {
        return "signup/newMerchant";
    }

    @GetMapping("/access-denied")
    public String accessDenied() {
        return "access-denied";
    }

    @GetMapping("/logout")
    public String logout(HttpServletResponse response) {
        authTokenService.destroyAccessTokenCookie(response);
        return "redirect:/";
    }
}
