package com.agarly.backend.controllers;

import com.agarly.backend.models.StatusResponse;
import com.agarly.backend.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class VerificationController {

    private final UserService userService;

    @PostMapping("/register/verify")
    public ResponseEntity<StatusResponse> verifyEmail(
            @RequestParam(name = "email") String email,
            @RequestParam(name = "otp") String otp) {
        userService.verifyEmail(email, otp);
        return ResponseEntity.status(HttpStatus.CREATED).body(new StatusResponse("Email successfully verified!"));
    }

    @PostMapping("/register/resend-otp")
    public ResponseEntity<StatusResponse> resendOTP(@RequestParam(name = "email") String email) {
        userService.resendOtpByEmail(email);
        return ResponseEntity.ok(new StatusResponse("OTP resent successfully!"));
    }
}
