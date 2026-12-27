package com.agarly.backend.services.payment;

import com.agarly.backend.exceptions.PaymentConfigurationException;
import com.agarly.backend.models.User;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Thin HTTP client for the Paymob Accept API with explicit timeouts and
 * exact BigDecimal-to-piaster conversion.
 */
@Component
public class PaymobClient {

    private static final String BASE_URL = "https://accept.paymob.com/api";

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String apiKey;
    private final String cardIntegrationId;
    private final String walletIntegrationId;
    private final String fawryIntegrationId;
    private final String redirectUrl;

    public PaymobClient(
            @Value("${paymob.api-key:}") String apiKey,
            @Value("${paymob.card-id:}") String cardIntegrationId,
            @Value("${paymob.wallet-id:}") String walletIntegrationId,
            @Value("${paymob.fawry-id:}") String fawryIntegrationId,
            @Value("${app.frontend-url:http://localhost:4200}") String frontendUrl) {
        this.apiKey = apiKey;
        this.cardIntegrationId = cardIntegrationId;
        this.walletIntegrationId = walletIntegrationId;
        this.fawryIntegrationId = fawryIntegrationId;
        this.redirectUrl = frontendUrl.replaceAll("/+$", "") + "/dashboard";

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = RestClient.builder()
                .baseUrl(BASE_URL)
                .requestFactory(requestFactory)
                .build();
    }

    public static int toPiasters(BigDecimal amount) {
        if (amount == null) {
            throw new IllegalArgumentException("Payment amount must not be null");
        }
        return amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).intValueExact();
    }

    public String getAuthToken() {
        ensureConfigured(apiKey, "PAYMOB_API_KEY");
        JsonNode response = postJson("/auth/tokens", Map.of("api_key", apiKey));
        return requireTextField(response, "token", "Paymob auth token");
    }

    public String createOrder(String authToken, BigDecimal amount) {
        Map<String, Object> body = Map.of(
                "auth_token", authToken,
                "delivery_needed", "false",
                "amount_cents", String.valueOf(toPiasters(amount)),
                "currency", "EGP",
                "items", new Object[0]);
        JsonNode response = postJson("/ecommerce/orders", body);
        return requireTextField(response, "id", "Paymob order id");
    }

    public String getPaymentKey(User user, String authToken, String orderId, BigDecimal amount, String method) {
        String integrationId = resolveIntegrationId(method);
        Map<String, Object> body = new HashMap<>();
        body.put("auth_token", authToken);
        body.put("amount_cents", String.valueOf(toPiasters(amount)));
        body.put("expiration", 3600);
        body.put("order_id", orderId);
        body.put("billing_data", buildBillingData(user));
        body.put("currency", "EGP");
        body.put("integration_id", integrationId);
        body.put("redirection_url", redirectUrl);

        JsonNode response = postJson("/acceptance/payment_keys", body);
        return requireTextField(response, "token", "Paymob payment key");
    }

    private String resolveIntegrationId(String method) {
        return switch (method.toUpperCase()) {
            case "CARD" -> ensureConfigured(cardIntegrationId, "PAYMOB_CARD_ID");
            case "WALLET" -> ensureConfigured(walletIntegrationId, "PAYMOB_WALLET_ID");
            case "FAWRY" -> ensureConfigured(fawryIntegrationId, "PAYMOB_FAWRY_ID");
            default -> throw new IllegalArgumentException("Unknown payment method: " + method);
        };
    }

    private String ensureConfigured(String value, String envName) {
        if (value == null || value.isBlank()) {
            throw new PaymentConfigurationException(
                    "Paymob sandbox is not configured: missing " + envName + " in .env");
        }
        return value;
    }

    private JsonNode postJson(String path, Map<String, Object> body) {
        String responseBody = restClient.post()
                .uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        if (responseBody == null || responseBody.isBlank()) {
            throw new IllegalStateException("Empty response from Paymob " + path);
        }
        try {
            return objectMapper.readTree(responseBody);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid JSON response from Paymob " + path, e);
        }
    }

    private String requireTextField(JsonNode node, String field, String label) {
        JsonNode value = node.get(field);
        if (value == null || value.asText().isBlank()) {
            throw new IllegalStateException("Missing " + label + " in Paymob response");
        }
        return value.asText();
    }

    private static Map<String, Object> buildBillingData(User user) {
        String email = requireUserField(user.getEmail(), "email");
        String firstName = requireUserField(user.getFirstName(), "first name");
        String lastName = requireUserField(user.getLastName(), "last name");
        String phoneNumber = requireUserField(user.getPhoneNumber(), "phone number");
        String city = (user.getProfile() != null && notBlank(user.getProfile().getCity()))
                ? user.getProfile().getCity()
                : "Cairo";

        Map<String, Object> billingData = new HashMap<>();
        billingData.put("email", email);
        billingData.put("first_name", firstName);
        billingData.put("last_name", lastName);
        billingData.put("phone_number", phoneNumber);
        billingData.put("country", "EG");
        billingData.put("city", city);
        // Paymob requires these fields, though User has no separate columns for them.
        billingData.put("street", "NA");
        billingData.put("building", "NA");
        billingData.put("floor", "NA");
        billingData.put("apartment", "NA");
        return billingData;
    }

    private static String requireUserField(String value, String fieldName) {
        if (!notBlank(value)) {
            throw new IllegalArgumentException("Please complete your profile (" + fieldName + ") before checkout");
        }
        return value;
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}
