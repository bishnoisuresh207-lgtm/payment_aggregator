package com.suresh.payment_aggregator.security;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class SignatureUtil {
    private static final String HMAC_SHA256 = "HmacSHA256";

    public static String generateSignature(String apiSecret, String timestamp, String httpMethod, String requestPath,
            String requestBody) {
        try {
            String payload = timestamp + httpMethod.toUpperCase() + requestPath
                    + (requestBody != null ? requestBody : "");
            Mac mac = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec secretKey = new SecretKeySpec(apiSecret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256);
            mac.init(secretKey);
            byte[] rawHmac = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(rawHmac);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate signautre", e);
        }
    }
}
