package com.agarly.backend.services.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;

/**
 * Verifies Paymob transaction callback HMAC-SHA512 signatures using
 * Paymob's documented field concatenation order and constant-time comparison.
 */
@Slf4j
@Component
public class PaymobHmacVerifier {

    private final String hmacSecret;

    public PaymobHmacVerifier(@Value("${HMAC_SECRET:}") String hmacSecret) {
        this.hmacSecret = hmacSecret;
    }

    public boolean verify(Map<String, Object> payload, String receivedHmac) {
        if (hmacSecret == null || hmacSecret.isBlank()) {
            log.warn("Cannot verify Paymob webhook: HMAC_SECRET is not configured");
            return false;
        }
        if (payload == null || receivedHmac == null || receivedHmac.isBlank()) {
            return false;
        }

        Object objRaw = payload.get("obj");
        if (!(objRaw instanceof Map<?, ?> obj)) {
            return false;
        }

        String concatenated = buildSignaturePayload(obj);
        String computedHex = computeHmacSha512Hex(concatenated);
        if (computedHex == null) {
            return false;
        }

        return MessageDigest.isEqual(
                computedHex.getBytes(StandardCharsets.UTF_8),
                receivedHmac.toLowerCase().getBytes(StandardCharsets.UTF_8));
    }

    public static String extractOrderId(Map<?, ?> obj) {
        Object order = obj.get("order");
        if (order instanceof Map<?, ?> orderMap && orderMap.get("id") != null) {
            return String.valueOf(orderMap.get("id"));
        }
        return order != null ? String.valueOf(order) : "";
    }

    private String buildSignaturePayload(Map<?, ?> obj) {
        StringBuilder sb = new StringBuilder();
        sb.append(valueOrEmpty(obj, "amount_cents"));
        sb.append(valueOrEmpty(obj, "created_at"));
        sb.append(valueOrEmpty(obj, "currency"));
        sb.append(valueOrEmpty(obj, "error_occured"));
        sb.append(valueOrEmpty(obj, "has_parent_transaction"));
        sb.append(valueOrEmpty(obj, "id"));
        sb.append(valueOrEmpty(obj, "integration_id"));
        sb.append(valueOrEmpty(obj, "is_3d_secure"));
        sb.append(valueOrEmpty(obj, "is_auth"));
        sb.append(valueOrEmpty(obj, "is_capture"));
        sb.append(valueOrEmpty(obj, "is_refunded"));
        sb.append(valueOrEmpty(obj, "is_standalone_payment"));
        sb.append(valueOrEmpty(obj, "is_voided"));
        sb.append(extractOrderId(obj));
        sb.append(valueOrEmpty(obj, "owner"));
        sb.append(valueOrEmpty(obj, "pending"));

        if (obj.get("source_data") instanceof Map<?, ?> sourceData) {
            sb.append(valueOrEmpty(sourceData, "pan"));
            sb.append(valueOrEmpty(sourceData, "sub_type"));
            sb.append(valueOrEmpty(sourceData, "type"));
        }

        sb.append(valueOrEmpty(obj, "success"));
        return sb.toString();
    }

    private String computeHmacSha512Hex(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            SecretKeySpec keySpec = new SecretKeySpec(hmacSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
            mac.init(keySpec);
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            log.error("Failed to compute Paymob HMAC-SHA512", e);
            return null;
        }
    }

    private static String valueOrEmpty(Map<?, ?> map, String key) {
        Object value = map.get(key);
        return value != null ? String.valueOf(value) : "";
    }
}
