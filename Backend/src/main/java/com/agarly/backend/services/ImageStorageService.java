package com.agarly.backend.services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class ImageStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_FILE_BYTES = 5L * 1024 * 1024;

    private final Path rootLocation = Paths.get("uploads").toAbsolutePath().normalize();
    private final String backendUrl;

    public ImageStorageService(@Value("${app.backend-url:http://localhost:8080}") String backendUrl) {
        this.backendUrl = backendUrl.replaceAll("/+$", "");
        try {
            Files.createDirectories(rootLocation);
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize upload storage directory", e);
        }
    }

    public String store(MultipartFile file) {
        String extension = validateAndExtractExtension(file);
        String storedFilename = UUID.randomUUID() + "." + extension;
        Path destination = rootLocation.resolve(storedFilename).normalize();
        if (!destination.startsWith(rootLocation)) {
            throw new IllegalArgumentException("Invalid upload destination");
        }

        try {
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            return backendUrl + "/uploads/" + storedFilename;
        } catch (IOException e) {
            log.error("Failed to store uploaded image", e);
            throw new UncheckedIOException("Failed to store uploaded image", e);
        }
    }

    private String validateAndExtractExtension(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File must not be empty");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("File exceeds 5MB limit");
        }

        String rawName = file.getOriginalFilename();
        if (rawName == null || rawName.isBlank()) {
            throw new IllegalArgumentException("Missing filename");
        }
        // Reject explicit traversal segments before normalizing.
        if (rawName.contains("..") || rawName.contains("/") || rawName.contains("\\")) {
            throw new IllegalArgumentException("Invalid filename");
        }

        String safeBaseName = Paths.get(rawName).getFileName().toString();
        String extension = extractExtension(safeBaseName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Unsupported file type. Allowed: jpg, jpeg, png, webp");
        }

        String contentType = file.getContentType();
        if (contentType != null && !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Unsupported image content type");
        }
        return extension;
    }

    private String extractExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == filename.length() - 1) {
            return "";
        }
        return filename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }
}
