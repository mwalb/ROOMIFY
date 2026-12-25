package com.ROOMIFY.Roomify.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Lightweight, zero-third-party-SaaS SMS dispatcher.
 * Connects to a user-owned HTTP SMS gateway (for example an Android phone running an HTTP SMS Gateway app
 * with a local SIM card). Sends JSON: {"to": "+255...", "message": "..."}.
 */
@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    @Value("${sms.gateway.enabled:false}")
    private boolean gatewayEnabled;

    @Value("${sms.gateway.url:}")
    private String gatewayUrl;

    @Value("${sms.gateway.token:}")
    private String gatewayToken;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    public boolean isConfigured() {
        return gatewayEnabled && gatewayUrl != null && !gatewayUrl.isBlank();
    }

    public String normalizePhone(String rawPhone) {
        if (rawPhone == null || rawPhone.isBlank()) {
            return "";
        }
        String trimmed = rawPhone.trim();
        String digits = trimmed.replaceAll("[^0-9]", "");
        if (digits.length() == 10 && digits.startsWith("0")) {
            return "+255" + digits.substring(1);
        }
        if (digits.length() == 9) {
            return "+255" + digits;
        }
        if (digits.startsWith("255") && digits.length() == 12) {
            return "+" + digits;
        }
        return trimmed.startsWith("+") ? ("+" + digits) : digits;
    }

    public boolean sendSms(String rawPhone, String message) {
        if (!isConfigured()) {
            log.debug("Self-hosted SMS gateway is disabled or SMS_GATEWAY_URL is blank");
            return false;
        }
        String to = normalizePhone(rawPhone);
        if (to.isBlank() || message == null || message.isBlank()) {
            return false;
        }

        try {
            String targetUrl = gatewayUrl.trim();
            Object payload;
            if (targetUrl.contains("sms-gate") || targetUrl.endsWith("/message") || targetUrl.endsWith("/messages")) {
                Map<String, Object> capcomPayload = new LinkedHashMap<>();
                capcomPayload.put("message", message);
                capcomPayload.put("phoneNumbers", java.util.List.of(to));
                payload = capcomPayload;
            } else {
                Map<String, String> simplePayload = new LinkedHashMap<>();
                simplePayload.put("to", to);
                simplePayload.put("message", message);
                payload = simplePayload;
            }

            String json = objectMapper.writeValueAsString(payload);
            Request.Builder reqBuilder = new Request.Builder()
                    .url(targetUrl)
                    .post(RequestBody.create(json, JSON))
                    .addHeader("Content-Type", "application/json");

            if (gatewayToken != null && !gatewayToken.isBlank()) {
                String tokenTrimmed = gatewayToken.trim();
                if (tokenTrimmed.contains(":")) {
                    String basic = java.util.Base64.getEncoder().encodeToString(
                            tokenTrimmed.getBytes(java.nio.charset.StandardCharsets.UTF_8)
                    );
                    reqBuilder.addHeader("Authorization", "Basic " + basic);
                } else {
                    reqBuilder.addHeader("Authorization", "Bearer " + tokenTrimmed);
                }
            }

            try (Response response = httpClient.newCall(reqBuilder.build()).execute()) {
                if (response.isSuccessful()) {
                    log.info("SMS dispatched via self-hosted gateway to {}", maskPhone(to));
                    return true;
                }
                log.warn("Self-hosted SMS gateway returned HTTP {} for {}", response.code(), maskPhone(to));
                return false;
            }
        } catch (Exception e) {
            log.warn("Failed to deliver SMS via self-hosted gateway to {}: {}", maskPhone(to), e.getMessage());
            return false;
        }
    }

    public static String maskPhone(String phone) {
        if (phone == null || phone.isBlank()) return "";
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.length() <= 4) return "****";
        return "****" + digits.substring(digits.length() - 4);
    }
}
