package com.agarly.backend.services;

import com.agarly.backend.dtos.RegisterRequest;
import com.agarly.backend.exceptions.ResourceNotFoundException;
import com.agarly.backend.models.Enums.AuthProvider;
import com.agarly.backend.models.Enums.TransactionType;
import com.agarly.backend.models.LoginCredentials;
import com.agarly.backend.models.User;
import com.agarly.backend.repos.TransactionRepository;
import com.agarly.backend.repos.UserRepository;
import com.agarly.backend.utils.OtpGenerator;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private AuthenticationManager authManager;

    @Autowired
    private JWTService jwtService;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    @Transactional
    public void register(RegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().isBlank()
                || request.getEmail() == null || request.getEmail().isBlank()
                || request.getPassword() == null || request.getPassword().isBlank()) {
            throw new IllegalArgumentException("Username, email, and password are required");
        }
        String username = request.getUsername().trim();
        String email = request.getEmail().trim();
        if (userRepository.findByUsername(username) != null) {
            throw new IllegalArgumentException("Username is already in use");
        }
        User existingUser = userRepository.findByEmail(email);
        String otp = new OtpGenerator().generateOTP();

        if (existingUser != null) {
            if (Boolean.TRUE.equals(existingUser.getVerified())) {
                throw new IllegalArgumentException("Email is already in use");
            }
            existingUser.setOtp(otp);
            userRepository.save(existingUser);
            emailService.sendVerificationEmail(existingUser.getEmail(), otp);
            log.info("Resent verification OTP for pending account registration");
            return;
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setPhoneNumber(request.getPhoneNumber());
        user.setAddress(request.getAddress());
        user.setOtp(otp);
        user.setVerified(false);
        user.setActivated(true);
        user.setBlocked(false);
        user.setBanned(false);
        user.setWalletBalance(BigDecimal.ZERO);
        user.setProvider(AuthProvider.LOCAL);
        userRepository.save(user);
        emailService.sendVerificationEmail(user.getEmail(), otp);
        log.info("Registered new account and dispatched verification OTP");
    }

    public void verifyEmail(String email, String otp) {
        User user = userRepository.findByEmail(email);
        if (user == null) {
            throw new ResourceNotFoundException("User not found!");
        }
        if (user.getOtp() == null) {
            throw new IllegalArgumentException("OTP expired! Please request a new one.");
        }
        if (!user.getOtp().equals(otp)) {
            log.debug("OTP verification failed: mismatch");
            throw new IllegalArgumentException("Incorrect OTP!");
        }
        user.setOtp(null);
        user.setVerified(true);
        userRepository.save(user);
        log.info("Email verification succeeded");
    }

    public void resendOtpByEmail(String email) {
        User user = userRepository.findByEmail(email);
        if (user == null) {
            throw new ResourceNotFoundException("User not found!");
        }
        resendOtpForUser(user);
    }

    public void resendOtpForUser(User user) {
        if (Boolean.TRUE.equals(user.getVerified())) {
            throw new IllegalArgumentException("Email already verified!");
        }
        String newOtp = new OtpGenerator().generateOTP();
        user.setOtp(newOtp);
        userRepository.save(user);
        emailService.sendVerificationEmail(user.getEmail(), newOtp);
        log.info("Resent email verification OTP");
    }

    public BigDecimal getTransactionSum(Long userId, TransactionType type) {
        BigDecimal sum = transactionRepository.sumAmountByUserIdAndType(userId, type);
        return sum != null ? sum : BigDecimal.ZERO;
    }

    public BigDecimal getNetSpent(Long userId) {
        BigDecimal totalPayment = getTransactionSum(userId, TransactionType.PAYMENT);
        BigDecimal totalRefund = getTransactionSum(userId, TransactionType.REFUND);
        return totalPayment.subtract(totalRefund);
    }

    public String verify(LoginCredentials userCredentials) {
        User user = userRepository.findByEmail(userCredentials.getEmail());
        Authentication authentication = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(user.getUsername(), userCredentials.getPassword()));
        if (authentication.isAuthenticated()) {
            return jwtService.generateToken(user.getUsername());
        } else {
            return "fail";
        }
    }
    // public void deleteById(Long id) {
    // userRepository.deleteById(id);
    // }

    @Value("${app.google.client-id:}")
    private String googleClientId;

    public User loginWithGoogle(String idTokenString) {
        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(),
                    new GsonFactory())
                    .setAudience(java.util.Collections.singletonList(googleClientId))
                    .build();

            GoogleIdToken idToken = verifier.verify(idTokenString);
            if (idToken != null) {
                GoogleIdToken.Payload payload = idToken.getPayload();
                log.debug("Verified Google ID token");
                String email = payload.getEmail();
                String firstName = (String) payload.get("given_name");
                String lastName = (String) payload.get("family_name");

                User user = userRepository.findByEmail(email);
                if (user == null) {
                    user = new User();
                    user.setEmail(email);
                    user.setUsername(email.substring(0, email.indexOf("@")));
                    user.setFirstName(firstName);
                    user.setLastName(lastName);
                    user.setActivated(true);
                    user.setBlocked(false);
                    user.setProvider(AuthProvider.GOOGLE);
                    user.setVerified(true);
                    user.setProfileImageUrl((String) payload.get("picture"));
                }

                return user;
            } else {
                return null;
            }
        } catch (Exception e) {
            log.warn("Google token verification failed: {}", e.getMessage());
            return null;
        }
    }
}
