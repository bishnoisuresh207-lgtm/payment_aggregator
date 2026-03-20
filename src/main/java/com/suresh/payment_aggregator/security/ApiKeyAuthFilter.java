package com.suresh.payment_aggregator.security;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.suresh.payment_aggregator.entity.Merchant;
import com.suresh.payment_aggregator.enums.MerchantStatus;
import com.suresh.payment_aggregator.repository.MerchantRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class ApiKeyAuthFilter extends OncePerRequestFilter {
    @Autowired
    private MerchantRepository merchantRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String uri = request.getRequestURI();
        if (!uri.startsWith("/api/merchant/")) {
            filterChain.doFilter(request, response);
            return;
        }
        String apiKey = request.getHeader("X-API-KEY");
        String signature = request.getHeader("X-SIGNATURE");
        String timestamp = request.getHeader("X-TIMESTAMP");

        if (apiKey == null || signature == null || timestamp == null) {
            response.sendError(401, "Missing auth headers");
            return;
        }

        Merchant merchant = merchantRepository.findByApiKey(apiKey).orElse(null);
        if (merchant == null || merchant.getStatus() != MerchantStatus.ACTIVE) {
            response.sendError(401, "Invalid API Key");
            return;
        }

        long ts = Long.parseLong(timestamp);
        long now = Instant.now().getEpochSecond();

        if (Math.abs(now - ts) > 60) {
            response.sendError(401, "Request expired");
            return;
        }

        String path = request.getRequestURI().replaceFirst(request.getContextPath(),
                "").replaceAll("/+$", "");
        if (!path.startsWith("/api/merchant")) {
            filterChain.doFilter(request, response);
            return;
        }
        // String expected = SignatureUtil.generateSignature(merchant.getApiSecret(),
        // timestamp, request.getMethod(), path,
        // "");
        // if (!expected.equals(signature)) {
        // response.sendError(401, "Invalid signature");
        // return;
        // }
        // Auth Success
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(merchant.getMerchantId(),
                null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
        filterChain.doFilter(request, response);
    }

}