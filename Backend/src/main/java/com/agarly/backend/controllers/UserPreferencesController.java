package com.agarly.backend.controllers;

import com.agarly.backend.dtos.PrivacySettingsDTO;
import com.agarly.backend.dtos.UserPreferencesDTO;
import com.agarly.backend.models.UserPrincipal;
import com.agarly.backend.services.UserPreferencesService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user/preferences")
@RequiredArgsConstructor
public class UserPreferencesController {

    private final UserPreferencesService preferencesService;

    @GetMapping
    public ResponseEntity<UserPreferencesDTO> getPreferences(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(preferencesService.getPreferences(principal.getId()));
    }

    @PutMapping
    public ResponseEntity<UserPreferencesDTO> updatePreferences(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody UserPreferencesDTO dto) {
        return ResponseEntity.ok(preferencesService.updatePreferences(principal.getId(), dto));
    }

    @GetMapping("/privacy")
    public ResponseEntity<PrivacySettingsDTO> getPrivacySettings(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(preferencesService.getPrivacySettings(principal.getId()));
    }

    @PutMapping("/privacy")
    public ResponseEntity<PrivacySettingsDTO> updatePrivacySettings(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody PrivacySettingsDTO dto) {
        return ResponseEntity.ok(preferencesService.updatePrivacySettings(principal.getId(), dto));
    }

    @PostMapping("/download-data")
    public ResponseEntity<byte[]> downloadUserData(@AuthenticationPrincipal UserPrincipal principal) {
        byte[] jsonData = preferencesService.exportUserData(principal.getId());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setContentDispositionFormData("attachment", "my-agarly-data.json");
        return ResponseEntity.ok().headers(headers).body(jsonData);
    }

    @DeleteMapping("/account")
    public ResponseEntity<Map<String, String>> deleteAccount(@AuthenticationPrincipal UserPrincipal principal) {
        preferencesService.deleteAccount(principal.getId());
        return ResponseEntity.ok(Map.of("message",
                "Account deletion initiated. Your account will be fully removed within 30 days."));
    }
}
