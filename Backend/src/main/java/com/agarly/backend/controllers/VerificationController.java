package com.agarly.backend.controllers;

import com.agarly.backend.models.StatusResponse;
import com.agarly.backend.models.User;
import com.agarly.backend.repos.UserRepository;
import com.agarly.backend.services.EmailService;
import com.agarly.backend.utils.OtpGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
public class VerificationController {

    private final UserRepository userRepository;
    private final EmailService emailService;

    @PostMapping("/register/verify")
    public ResponseEntity<StatusResponse> verifyEmail(
            @RequestParam(name = "email") String email,
            @RequestParam(name = "otp") String otp) {
        User user = userRepository.findByEmail(email);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new StatusResponse("User not found!"));
        }

        if (user.getOtp() == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new StatusResponse("OTP expired! Please request a new one."));
        }

        if (!user.getOtp().equals(otp)) {
            log.debug("OTP verification failed: mismatch");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new StatusResponse("Incorrect OTP!"));
        }

        user.setOtp(null);
        user.setVerified(true);
        userRepository.save(user);
        log.info("Email verification succeeded");

        return ResponseEntity.status(HttpStatus.CREATED).body(new StatusResponse("Email successfully verified!"));
    }

    @PostMapping("/register/resend-otp")
    public ResponseEntity<StatusResponse> resendOTP(@RequestParam(name = "email") String email) {
        User user = userRepository.findByEmail(email);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new StatusResponse("User not found!"));
        }

        if (Boolean.TRUE.equals(user.getVerified())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new StatusResponse("Email already verified!"));
        }

        OtpGenerator generator = new OtpGenerator();
        String newOtp = generator.generateOTP();
        user.setOtp(newOtp);
        userRepository.save(user);

        emailService.sendVerificationEmail(email, newOtp);
        log.info("Resent email verification OTP");
        return ResponseEntity.ok(new StatusResponse("OTP resent successfully!"));
    }
}
