package com.agarly.backend.services;

import com.agarly.backend.models.Enums.AuthProvider;
import com.agarly.backend.models.LoginCredentials;
import com.agarly.backend.models.User;
import com.agarly.backend.repos.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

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
    private com.agarly.backend.repos.TransactionRepository transactionRepository;

    public User findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public User findById(Long id) {
        return userRepository.findById(id).orElse(null);
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public Boolean existsByUsername(String username) {
        return userRepository.existsByUsername(username);
    }

    public Boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    public java.math.BigDecimal getTransactionSum(Long userId, com.agarly.backend.models.Enums.TransactionType type) {
        java.math.BigDecimal sum = transactionRepository.sumAmountByUserIdAndType(userId, type);
        return sum != null ? sum : java.math.BigDecimal.ZERO;
    }

    public java.math.BigDecimal getNetSpent(Long userId) {
        java.math.BigDecimal totalPayment = getTransactionSum(userId,
                com.agarly.backend.models.Enums.TransactionType.PAYMENT);
        java.math.BigDecimal totalRefund = getTransactionSum(userId,
                com.agarly.backend.models.Enums.TransactionType.REFUND);
        return totalPayment.subtract(totalRefund);
    }

    public User save(User user) {
        return userRepository.save(user);
    }

    public String verify(LoginCredentials userCredentials) {
        User user = findByEmail(userCredentials.getEmail());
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

    @org.springframework.beans.factory.annotation.Value("${app.google.client-id:}")
    private String googleClientId;

    public User loginWithGoogle(String idTokenString) {
        try {
            com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier verifier = new com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier.Builder(
                    new com.google.api.client.http.javanet.NetHttpTransport(),
                    new com.google.api.client.json.gson.GsonFactory())
                    .setAudience(java.util.Collections.singletonList(googleClientId))
                    .build();

            com.google.api.client.googleapis.auth.oauth2.GoogleIdToken idToken = verifier.verify(idTokenString);
            if (idToken != null) {
                com.google.api.client.googleapis.auth.oauth2.GoogleIdToken.Payload payload = idToken.getPayload();
                log.debug("Verified Google ID token");
                String email = payload.getEmail();
                String firstName = (String) payload.get("given_name");
                String lastName = (String) payload.get("family_name");

                User user = findByEmail(email);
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
