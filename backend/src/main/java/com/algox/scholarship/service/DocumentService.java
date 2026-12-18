package com.algox.scholarship.service;

import com.algox.scholarship.exception.ApiException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Validates and persists uploaded supporting documents under ./uploads with UUID filenames.
 */
@Service
public class DocumentService {

    private static final Map<String, Set<String>> ALLOWED_TYPES = Map.of(
            ".pdf", Set.of("application/pdf"),
            ".png", Set.of("image/png"),
            ".jpg", Set.of("image/jpeg", "image/jpg"),
            ".jpeg", Set.of("image/jpeg", "image/jpg")
    );

    private final Path uploadRoot;
    private final long maxFileSizeBytes;

    public DocumentService(
            @Value("${app.upload.dir:./uploads}") String uploadDir,
            @Value("${app.upload.max-size-bytes:5242880}") long maxFileSizeBytes) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    public String storeDocument(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Uploaded file must not be empty");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "File size exceeds maximum allowed limit (5MB)");
        }

        String extension = extractExtension(file.getOriginalFilename());
        Set<String> expectedContentTypes = ALLOWED_TYPES.get(extension);
        if (expectedContentTypes == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported file type. Allowed: PDF, PNG, JPG, JPEG");
        }

        String contentType = normalizeContentType(file.getContentType());
        if (contentType == null || !expectedContentTypes.contains(contentType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "File MIME type does not match allowed types (PDF, PNG, JPG, JPEG)");
        }

        String generatedFilename = UUID.randomUUID() + extension;
        try {
            Files.createDirectories(uploadRoot);
            Path targetPath = uploadRoot.resolve(generatedFilename).normalize();
            if (!targetPath.startsWith(uploadRoot)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid target upload path");
            }
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
            return generatedFilename;
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store uploaded document");
        }
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null) {
            return null;
        }
        int semicolon = contentType.indexOf(';');
        String baseType = semicolon >= 0 ? contentType.substring(0, semicolon) : contentType;
        return baseType.trim().toLowerCase(Locale.ROOT);
    }

    private String extractExtension(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        int lastSlash = Math.max(originalFilename.lastIndexOf('/'), originalFilename.lastIndexOf('\\'));
        String filename = lastSlash >= 0 ? originalFilename.substring(lastSlash + 1) : originalFilename;
        int lastDot = filename.lastIndexOf('.');
        if (lastDot < 0 || lastDot == filename.length() - 1) {
            return "";
        }
        return filename.substring(lastDot).toLowerCase(Locale.ROOT);
    }
}
