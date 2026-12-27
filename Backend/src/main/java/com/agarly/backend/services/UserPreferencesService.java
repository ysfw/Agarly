package com.agarly.backend.services;

import com.agarly.backend.dtos.PrivacySettingsDTO;
import com.agarly.backend.dtos.UserPreferencesDTO;
import com.agarly.backend.exceptions.ResourceNotFoundException;
import com.agarly.backend.models.User;
import com.agarly.backend.repos.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserPreferencesService {

    private final UserRepository userRepository;

    public UserPreferencesDTO getPreferences(Long userId) {
        User user = requireUser(userId);
        return UserPreferencesDTO.builder()
                .pushNotificationsEnabled(user.isPushNotificationsEnabled())
                .build();
    }

    public UserPreferencesDTO updatePreferences(Long userId, UserPreferencesDTO dto) {
        User user = requireUser(userId);
        user.setPushNotificationsEnabled(dto.isPushNotificationsEnabled());
        userRepository.save(user);
        return dto;
    }

    public PrivacySettingsDTO getPrivacySettings(Long userId) {
        User user = requireUser(userId);
        return PrivacySettingsDTO.builder()
                .profileVisibility(user.getProfileVisibility() != null ? user.getProfileVisibility() : "EVERYONE")
                .showContactInfo(user.isShowContactInfo())
                .hideAddress(user.isHideAddress())
                .onlyVerifiedMembers(user.isOnlyVerifiedMembers())
                .build();
    }

    public PrivacySettingsDTO updatePrivacySettings(Long userId, PrivacySettingsDTO dto) {
        User user = requireUser(userId);
        user.setProfileVisibility(dto.getProfileVisibility());
        user.setShowContactInfo(dto.isShowContactInfo());
        user.setHideAddress(dto.isHideAddress());
        user.setOnlyVerifiedMembers(dto.isOnlyVerifiedMembers());
        userRepository.save(user);
        return dto;
    }

    public byte[] exportUserData(Long userId) {
        User user = requireUser(userId);
        Map<String, Object> userData = new HashMap<>();
        userData.put("id", user.getId());
        userData.put("email", user.getEmail());
        userData.put("firstName", user.getFirstName());
        userData.put("lastName", user.getLastName());
        userData.put("username", user.getUsername());
        userData.put("phoneNumber", user.getPhoneNumber());
        userData.put("address", user.getAddress());
        userData.put("verified", user.getVerified());
        userData.put("createdAt", user.getCreatedAt());
        userData.put("preferences", Map.of("pushNotifications", user.isPushNotificationsEnabled()));

        Map<String, Object> privacyMap = new HashMap<>();
        privacyMap.put("profileVisibility",
                user.getProfileVisibility() != null ? user.getProfileVisibility() : "EVERYONE");
        privacyMap.put("showContactInfo", user.isShowContactInfo());
        privacyMap.put("hideAddress", user.isHideAddress());
        privacyMap.put("onlyVerifiedMembers", user.isOnlyVerifiedMembers());
        userData.put("privacy", privacyMap);

        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.findAndRegisterModules();
            return mapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(userData);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to export user data", e);
        }
    }

    public void deleteAccount(Long userId) {
        User user = requireUser(userId);
        user.setBanned(true);
        userRepository.save(user);
    }

    private User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
