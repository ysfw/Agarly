package com.agarly.backend.exceptions;

import com.agarly.backend.models.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsAuthNotFoundAndPaymentConfigErrorsToExpectedStatuses() {
        assertEquals(HttpStatus.BAD_REQUEST,
                handler.handleWrongPassword(new WrongPasswordException("bad")).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED,
                handler.handleBadCredentials(new BadCredentialsException("bad")).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND,
                handler.handleNotFound(new ResourceNotFoundException("missing")).getStatusCode());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE,
                handler.handlePaymentConfig(new PaymentConfigurationException("unset")).getStatusCode());
    }

    @Test
    void preservesSpringErrorResponseAndMapsMalformedRequestsTo400() {
        assertEquals(HttpStatus.NOT_FOUND,
                handler.handleGeneralError(new ResponseStatusException(HttpStatus.NOT_FOUND, "Offer not found"))
                        .getStatusCode());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE,
                handler.handleGeneralError(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Email down"))
                        .getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                handler.handleMalformedRequest(new TypeMismatchException("abc", Long.class)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                handler.handleMalformedRequest(new HttpMessageNotReadableException("bad json", (org.springframework.http.HttpInputMessage) null))
                        .getStatusCode());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR,
                handler.handleGeneralError(new RuntimeException("boom")).getStatusCode());
    }

    @Test
    void userJsonAcceptsPasswordOnInputAndExcludesPasswordAndOtpOnOutput() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        User deserialized = mapper.readValue("{\"username\":\"alice\",\"password\":\"secret-pass\"}", User.class);
        assertEquals("secret-pass", deserialized.getPassword());

        User user = new User();
        user.setUsername("alice");
        user.setPassword("secret-hash");
        user.setOtp("123456");

        String json = mapper.writeValueAsString(user);

        assertTrue(json.contains("\"username\":\"alice\""));
        assertFalse(json.contains("password"));
        assertFalse(json.contains("secret-hash"));
        assertFalse(json.contains("otp"));
        assertFalse(json.contains("123456"));
    }
}
