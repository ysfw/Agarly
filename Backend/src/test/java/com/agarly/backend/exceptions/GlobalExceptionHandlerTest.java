package com.agarly.backend.exceptions;

import com.agarly.backend.models.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsAuthNotFoundAndPaymentConfigErrorsToExpectedStatuses() {
        assertEquals(HttpStatus.UNAUTHORIZED,
                handler.handleWrongPassword(new WrongPasswordException("bad")).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED,
                handler.handleWrongPassword(new BadCredentialsException("bad")).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND,
                handler.handleNotFound(new ResourceNotFoundException("missing")).getStatusCode());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE,
                handler.handlePaymentConfig(new PaymentConfigurationException("unset")).getStatusCode());
    }

    @Test
    void userJsonSerializationExcludesPasswordAndOtp() throws Exception {
        User user = new User();
        user.setUsername("alice");
        user.setPassword("secret-hash");
        user.setOtp("123456");

        ObjectMapper mapper = new ObjectMapper();
        String json = mapper.writeValueAsString(user);

        assertTrue(json.contains("\"username\":\"alice\""));
        assertFalse(json.contains("password"));
        assertFalse(json.contains("secret-hash"));
        assertFalse(json.contains("otp"));
        assertFalse(json.contains("123456"));
    }
}
