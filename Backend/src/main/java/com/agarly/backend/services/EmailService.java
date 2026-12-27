package com.agarly.backend.services;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String from;

    public void sendVerificationEmail(String email, String otp) {
        sendEmail(email, otp, "Email Verification", "Your verification code is:");
    }

    private void sendEmail(String email, String otp, String subject, String message) {
        if (from == null || from.isBlank()) {
            log.warn("Cannot send email: MAIL_USERNAME is not configured");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Email service is not configured. Please contact support.");
        }
        try {
            log.debug("Sending verification email");
            String content = """
                <div style="font-family: Arial, sans-serif; max-width: 600px; margin: auto; padding: 20px; border-radius: 8px; background-color: #f9f9f9; text-align: center;">
                    <h2 style="color: #333;">%s</h2>
                    <p style="font-size: 16px; color: #555;">%s</p>
                    <p style="font-size: 20px; font-weight: bold; color: #007bff;">%s</p>
                    <p style="font-size: 12px; color: #aaa;">This is your Agarly account verification code. Do not share it with anyone.</p>
                </div>
            """.formatted(subject, message, otp);

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true);
            helper.setTo(email);
            helper.setSubject(subject);
            helper.setFrom(from);
            helper.setText(content, true);
            mailSender.send(mimeMessage);
        } catch (Exception e) {
            log.error("Failed to send email: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Failed to send verification email. Please try again later.", e);
        }
    }
}
