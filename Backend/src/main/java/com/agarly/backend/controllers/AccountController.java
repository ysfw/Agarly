package com.agarly.backend.controllers;

import com.agarly.backend.models.Admin;
import com.agarly.backend.models.GoogleLoginRequest;
import com.agarly.backend.models.JWTResponse;
import com.agarly.backend.models.LoginCredentials;
import com.agarly.backend.models.StatusResponse;
import com.agarly.backend.models.User;
import com.agarly.backend.repos.AdminRepository;
import com.agarly.backend.services.EmailService;
import com.agarly.backend.services.JWTService;
import com.agarly.backend.services.UserService;
import com.agarly.backend.utils.OtpGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/account")
@RequiredArgsConstructor
public class AccountController {

    private final UserService userService;
    private final EmailService emailService;
    private final JWTService jwtService;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;

    @PostMapping("/register")
    @Transactional
    public ResponseEntity<StatusResponse> register(@RequestBody User user) {
        if (userService.findByUsername(user.getUsername()) != null) {
            return new ResponseEntity<>(new StatusResponse("Username is already in use"), HttpStatus.BAD_REQUEST);
        }
        User existingUser = userService.findByEmail(user.getEmail());
        OtpGenerator generator = new OtpGenerator();
        String otp = generator.generateOTP();

        if (existingUser != null) {
            if (Boolean.TRUE.equals(existingUser.getVerified())) {
                return new ResponseEntity<>(new StatusResponse("Email is already in use"), HttpStatus.BAD_REQUEST);
            }
            existingUser.setOtp(otp);
            userService.save(existingUser);
            emailService.sendVerificationEmail(existingUser.getEmail(), otp);
            log.info("Resent verification OTP for pending account registration");
            return ResponseEntity.ok(new StatusResponse("Verification code sent to email"));
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setOtp(otp);
        userService.save(user);
        emailService.sendVerificationEmail(user.getEmail(), otp);
        log.info("Registered new account and dispatched verification OTP");
        return ResponseEntity.ok(new StatusResponse("Verification code sent to email"));
    }

    @PostMapping("/login")
    public ResponseEntity<JWTResponse> login(@RequestBody LoginCredentials credentials) {
        User existingUser = userService.findByEmail(credentials.getEmail());
        if (existingUser == null) {
            log.debug("Login rejected: unknown email");
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
        }

        if (Boolean.TRUE.equals(existingUser.getBlocked())) {
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }

        if (Boolean.FALSE.equals(existingUser.getActivated())
                || existingUser.getPassword() == null
                || !passwordEncoder.matches(credentials.getPassword(), existingUser.getPassword())) {
            log.debug("Login rejected: invalid credentials");
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
        }

        String jwtToken = jwtService.generateToken(existingUser.getUsername());
        boolean isVerified = Boolean.TRUE.equals(existingUser.getVerified());
        return ResponseEntity.ok(new JWTResponse(
                jwtToken, isVerified, existingUser.getUsername(), existingUser.getEmail()));
    }

    @PostMapping("/Admin-login")
    public ResponseEntity<JWTResponse> adminLogin(@RequestBody LoginCredentials credentials) {
        Admin admin = adminRepository.findByEmail(credentials.getEmail()).orElse(null);
        if (admin == null || !passwordEncoder.matches(credentials.getPassword(), admin.getPassword())) {
            log.debug("Admin login rejected");
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
        }

        String token = jwtService.generateToken(admin.getEmail(), "ADMIN");
        log.info("Admin login successful");
        return ResponseEntity.ok(new JWTResponse(token, true, admin.getEmail(), admin.getEmail()));
    }

    @PreAuthorize("hasAuthority('ADMIN')")
    @PostMapping("/Admin-register")
    public ResponseEntity<?> adminRegister(@RequestBody LoginCredentials credentials) {
        if (adminRepository.findByEmail(credentials.getEmail()).isPresent()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new StatusResponse("This email already exists"));
        }

        Admin newAdmin = new Admin(
                credentials.getEmail(),
                passwordEncoder.encode(credentials.getPassword()),
                "Admin",
                "Account");
        Admin saved = adminRepository.save(newAdmin);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", saved.getId(),
                "email", saved.getEmail(),
                "firstName", saved.getFirstName(),
                "lastName", saved.getLastName()));
    }

    @PostMapping("/gAuth")
    public ResponseEntity<JWTResponse> googleLogin(@RequestBody GoogleLoginRequest request) {
        User user = userService.loginWithGoogle(request.getIdToken());
        if (user == null) {
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
        }
        if (Boolean.TRUE.equals(user.getBlocked())) {
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }

        userService.save(user);
        String token = jwtService.generateToken(user.getUsername());
        boolean isVerified = user.getVerified() != null ? user.getVerified() : true;
        return ResponseEntity.ok(new JWTResponse(token, isVerified, user.getUsername(), user.getEmail()));
    }
}
