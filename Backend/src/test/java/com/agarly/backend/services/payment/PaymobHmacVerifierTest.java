package com.agarly.backend.services.payment;

import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PaymobHmacVerifierTest {

    private static final String SECRET = "test-hmac-secret";
    private final PaymobHmacVerifier verifier = new PaymobHmacVerifier(SECRET);

    @Test
    void verifiesValidSignatureWithNestedOrderId() throws Exception {
        Map<String, Object> obj = baseObj();
        obj.put("order", Map.of("id", 98765));

        String concatenated = "19992026-01-01T00:00:00EGPfalsefalse111222falsefalsefalsefalsefalsefalse9876542false4242maskedcardtrue";
        String expectedHmac = hmacSha512Hex(concatenated);

        assertTrue(verifier.verify(Map.of("obj", obj), expectedHmac));
        assertEquals("98765", PaymobHmacVerifier.extractOrderId(obj));
    }

    @Test
    void rejectsTamperedPayloadAndMissingHeader() {
        Map<String, Object> obj = baseObj();
        assertFalse(verifier.verify(Map.of("obj", obj), "invalid-signature"));
        assertFalse(verifier.verify(Map.of("obj", obj), ""));
        assertFalse(verifier.verify(Map.of("obj", obj), null));
    }

    @Test
    void rejectsWhenSecretNotConfigured() {
        PaymobHmacVerifier unconfigured = new PaymobHmacVerifier("");
        assertFalse(unconfigured.verify(Map.of("obj", baseObj()), "invalid-signature"));
    }

    private Map<String, Object> baseObj() {
        Map<String, Object> obj = new HashMap<>();
        obj.put("amount_cents", "1999");
        obj.put("created_at", "2026-01-01T00:00:00");
        obj.put("currency", "EGP");
        obj.put("error_occured", false);
        obj.put("has_parent_transaction", false);
        obj.put("id", "111");
        obj.put("integration_id", "222");
        obj.put("is_3d_secure", false);
        obj.put("is_auth", false);
        obj.put("is_capture", false);
        obj.put("is_refunded", false);
        obj.put("is_standalone_payment", false);
        obj.put("is_voided", false);
        obj.put("order", "98765");
        obj.put("owner", "42");
        obj.put("pending", false);
        obj.put("source_data", Map.of("pan", "4242", "sub_type", "masked", "type", "card"));
        obj.put("success", true);
        return obj;
    }

    private String hmacSha512Hex(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA512");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
        return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}
