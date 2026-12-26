package com.agarly.backend.controllers;

import com.agarly.backend.dtos.InitiatePaymentRequest;
import com.agarly.backend.dtos.InitiatePaymentResponse;
import com.agarly.backend.dtos.TransactionDTO;
import com.agarly.backend.models.UserPrincipal;
import com.agarly.backend.services.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/initiate")
    public ResponseEntity<InitiatePaymentResponse> initiatePayment(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody InitiatePaymentRequest request) {
        InitiatePaymentResponse response = paymentService.initiatePayment(principal.getId(), request);
        return response.isSuccess() ? ResponseEntity.ok(response) : ResponseEntity.badRequest().body(response);
    }

    @PostMapping("/webhook")
    public ResponseEntity<Map<String, String>> handleWebhook(
            @RequestBody Map<String, Object> payload,
            @RequestHeader(value = "hmac", required = false) String hmacHeader) {
        boolean success = paymentService.handleWebhook(payload, hmacHeader);
        return success
                ? ResponseEntity.ok(Map.of("status", "received"))
                : ResponseEntity.badRequest().body(Map.of("status", "failed"));
    }

    @GetMapping("/verify")
    public ResponseEntity<Map<String, Object>> verifyPayment(@RequestParam Map<String, String> params) {
        return ResponseEntity.ok(Map.of("verified", paymentService.verifyPayment(params)));
    }

    @GetMapping("/history")
    public ResponseEntity<Page<TransactionDTO>> getTransactionHistory(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<TransactionDTO> history = paymentService.getTransactionHistory(
                principal.getId(), PageRequest.of(page, size));
        return ResponseEntity.ok(history);
    }
}
