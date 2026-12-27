package com.agarly.backend.controllers;

import com.agarly.backend.dtos.PublicUserProfileDTO;
import com.agarly.backend.models.Enums.ItemStatus;
import com.agarly.backend.models.Enums.TransactionType;
import com.agarly.backend.models.Item;
import com.agarly.backend.models.StatusResponse;
import com.agarly.backend.models.User;
import com.agarly.backend.repos.ItemRepository;
import com.agarly.backend.repos.ReviewRepository;
import com.agarly.backend.repos.UserRepository;
import com.agarly.backend.services.EmailService;
import com.agarly.backend.services.JWTService;
import com.agarly.backend.services.UserService;
import com.agarly.backend.utils.OtpGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final ItemRepository itemRepository;
    private final ReviewRepository reviewRepository;
    private final EmailService emailService;
    private final JWTService jwtService;

    @GetMapping("username/{username}")
    public ResponseEntity<PublicUserProfileDTO> findByUsername(
            @PathVariable String username,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        User user = userRepository.findByUsername(username);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(toProfileDTO(user, extractViewer(authHeader)));
    }

    @GetMapping("email/{email}")
    public ResponseEntity<PublicUserProfileDTO> findByEmail(
            @PathVariable String email,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        User user = userRepository.findByEmail(email);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(toProfileDTO(user, extractViewer(authHeader)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PublicUserProfileDTO> getUserProfile(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(toProfileDTO(user, extractViewer(authHeader)));
    }

    @GetMapping("/{id}/items")
    public ResponseEntity<List<Item>> getUserItems(@PathVariable Long id) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        List<Item> items = itemRepository.findByOwnerAndStatus(user, ItemStatus.APPROVED);
        return ResponseEntity.ok(items);
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<StatusResponse> resendVerification(
            @RequestHeader("Authorization") String authHeader) {
        try {
            String token = authHeader.substring(7);
            String username = jwtService.extractUsername(token);

            User user = userRepository.findByUsername(username);
            if (user == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new StatusResponse("User not found"));
            }

            if (Boolean.TRUE.equals(user.getVerified())) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(new StatusResponse("Email already verified"));
            }

            OtpGenerator generator = new OtpGenerator();
            String newOtp = generator.generateOTP();
            user.setOtp(newOtp);
            userRepository.save(user);

            emailService.sendVerificationEmail(user.getEmail(), newOtp);
            return ResponseEntity.ok(new StatusResponse("Verification email sent successfully"));
        } catch (Exception e) {
            log.warn("Failed to resend verification email: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new StatusResponse("Failed to send verification email"));
        }
    }

    private User extractViewer(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        try {
            String token = authHeader.substring(7);
            String viewerUsername = jwtService.extractUsername(token);
            return userRepository.findByUsername(viewerUsername);
        } catch (Exception e) {
            return null;
        }
    }

    private PublicUserProfileDTO toProfileDTO(User user, User viewer) {
        Long totalItemsPosted = itemRepository.countByOwner(user);
        Double avgRating = reviewRepository.findAverageRatingByUserId(user.getId()).orElse(0.0);
        BigDecimal totalEarnings = userService.getTransactionSum(user.getId(), TransactionType.PAYOUT);
        BigDecimal totalSpent = userService.getNetSpent(user.getId());
        return new PublicUserProfileDTO(user, totalItemsPosted, avgRating, totalEarnings, totalSpent, viewer, true);
    }
}
