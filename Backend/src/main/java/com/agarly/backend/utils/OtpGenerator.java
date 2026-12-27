package com.agarly.backend.utils;

import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Getter
@Setter
@Component
public class OtpGenerator {
    private static final SecureRandom RANDOM = new SecureRandom();
    private String otp;

    public String generateOTP() {
        StringBuilder sb = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        this.otp = sb.toString();
        return sb.toString();
    }

}
