package com.krishisetu.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishisetu.backend.config.AppProperties;
import com.krishisetu.backend.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class RazorpayClientService {

    private static final Logger log = LoggerFactory.getLogger(RazorpayClientService.class);
    private static final String HMAC_SHA256 = "HmacSHA256";

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public RazorpayClientService(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public boolean isConfigured() {
        return appProperties.getRazorpay().isConfigured();
    }

    public String getPublicKeyId() {
        return isConfigured() ? appProperties.getRazorpay().getKeyId() : "";
    }

    public String getCurrency() {
        return appProperties.getRazorpay().getCurrency();
    }

    public String getCompanyName() {
        return appProperties.getRazorpay().getCompanyName();
    }

    public String createOrder(long amountPaise, String receiptNo, Map<String, String> notes) {
        if (!isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "RAZORPAY_NOT_CONFIGURED",
                    "Razorpay TEST credentials are not configured on the backend. " +
                    "Please set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET in backend/src/main/resources/application-local.properties.");
        }
        try {
            AppProperties.Razorpay cfg = appProperties.getRazorpay();
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("amount", amountPaise);
            body.put("currency", cfg.getCurrency());
            body.put("receipt", receiptNo);
            body.put("payment_capture", 1);
            if (notes != null && !notes.isEmpty()) {
                body.put("notes", notes);
            }

            String jsonBody = objectMapper.writeValueAsString(body);
            String credentials = cfg.getKeyId() + ":" + cfg.getKeySecret();
            String basicAuth = "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(cfg.getApiBaseUrl() + "/orders"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", basicAuth)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("Razorpay order API failed ({}): {}", response.statusCode(), response.body());
                throw new ApiException(HttpStatus.BAD_GATEWAY, "RAZORPAY_ORDER_FAILED",
                        "Razorpay could not create payment order (HTTP " + response.statusCode() + "). Verify your TEST keys.");
            }
            JsonNode node = objectMapper.readTree(response.body());
            String orderId = node.path("id").asText("");
            if (orderId.isBlank()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "RAZORPAY_INVALID_RESPONSE",
                        "Razorpay returned an empty order ID.");
            }
            return orderId;
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception e) {
            log.error("Razorpay order creation error", e);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "RAZORPAY_ERROR",
                    "Unable to reach Razorpay API: " + e.getMessage());
        }
    }

    /**
     * Constant-time verification of Razorpay Checkout signature:
     *   expected = HMAC_SHA256(razorpay_order_id + "|" + razorpay_payment_id, key_secret)
     */
    public boolean verifySignature(String orderId, String paymentId, String signature) {
        if (!isConfigured()) {
            return false;
        }
        return verifySignatureWithSecret(orderId, paymentId, signature, appProperties.getRazorpay().getKeySecret());
    }

    public boolean verifySignatureWithSecret(String orderId, String paymentId, String signature, String secret) {
        if (orderId == null || orderId.isBlank() || paymentId == null || paymentId.isBlank()
                || signature == null || signature.isBlank() || secret == null || secret.isBlank()) {
            return false;
        }
        try {
            String expected = computeSignature(orderId, paymentId, secret);
            return MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    signature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
            );
        } catch (Exception e) {
            return false;
        }
    }

    public static String computeSignature(String orderId, String paymentId, String secret) throws Exception {
        String payload = orderId + "|" + paymentId;
        Mac mac = Mac.getInstance(HMAC_SHA256);
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
        byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }
}
