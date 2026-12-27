package com.agarly.backend.controllers;

import com.agarly.backend.services.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Map;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PaymentControllerTest {

    private PaymentService paymentService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        paymentService = mock(PaymentService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new PaymentController(paymentService)).build();
    }

    @Test
    void webhookAcceptsValidHmacQueryParam() throws Exception {
        when(paymentService.handleWebhook(anyMap(), eq("valid-hmac"))).thenReturn(true);

        mockMvc.perform(post("/payments/webhook")
                        .param("hmac", "valid-hmac")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"obj\":{\"success\":true}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("received"));
    }

    @Test
    void webhookRejectsInvalidOrMissingHmacQueryParam() throws Exception {
        when(paymentService.handleWebhook(eq(Map.of("obj", Map.of("success", true))), eq("wrong-hmac")))
                .thenReturn(false);
        when(paymentService.handleWebhook(eq(Map.of("obj", Map.of("success", true))), isNull()))
                .thenReturn(false);

        mockMvc.perform(post("/payments/webhook")
                        .param("hmac", "wrong-hmac")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"obj\":{\"success\":true}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("failed"));

        mockMvc.perform(post("/payments/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"obj\":{\"success\":true}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("failed"));
    }
}
