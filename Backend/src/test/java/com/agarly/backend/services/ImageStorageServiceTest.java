package com.agarly.backend.services;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

class ImageStorageServiceTest {

    private final ImageStorageService service = new ImageStorageService("http://localhost:8080/");

    @Test
    void rejectsPathTraversalAndDisallowedExtensions() {
        MockMultipartFile traversal = new MockMultipartFile(
                "file", "../../evil.png", "image/png", new byte[]{1, 2, 3});
        assertThrows(IllegalArgumentException.class, () -> service.store(traversal));

        MockMultipartFile svg = new MockMultipartFile(
                "file", "icon.svg", "image/svg+xml", "<svg/>".getBytes());
        assertThrows(IllegalArgumentException.class, () -> service.store(svg));

        MockMultipartFile empty = new MockMultipartFile(
                "file", "photo.png", "image/png", new byte[0]);
        assertThrows(IllegalArgumentException.class, () -> service.store(empty));
    }

    @Test
    void storesValidPngAndBuildsConfiguredUrl() throws Exception {
        MockMultipartFile valid = new MockMultipartFile(
                "file", "camera.png", "image/png", new byte[]{1, 2, 3, 4});
        String url = service.store(valid);

        assertTrue(url.startsWith("http://localhost:8080/uploads/"));
        assertTrue(url.endsWith(".png"));

        String filename = url.substring(url.lastIndexOf('/') + 1);
        Path stored = Paths.get("uploads").toAbsolutePath().normalize().resolve(filename);
        try {
            assertTrue(Files.exists(stored));
        } finally {
            Files.deleteIfExists(stored);
        }
    }
}
