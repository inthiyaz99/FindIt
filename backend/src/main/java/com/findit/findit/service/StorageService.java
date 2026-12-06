package com.findit.findit.service;

import com.findit.findit.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class StorageService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_SUBDIRS = Set.of("items", "avatars", "vibes");

    private final Path uploadRoot;

    public StorageService(@Value("${findit.upload.dir:./uploads}") String uploadDir) {
        this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public String storeImage(MultipartFile file, String subdir) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select an image file to upload.");
        }
        if (!ALLOWED_SUBDIRS.contains(subdir)) {
            throw new BadRequestException("Invalid upload category.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BadRequestException("Image file size must not exceed 5 MB.");
        }

        String extension = detectImageExtension(file);
        String filename = UUID.randomUUID() + "." + extension;
        Path targetDir = uploadRoot.resolve(subdir).normalize();
        if (!targetDir.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid upload destination.");
        }

        try {
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(filename).normalize();
            if (!targetFile.startsWith(targetDir)) {
                throw new BadRequestException("Invalid file path.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/" + subdir + "/" + filename;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded image.", ex);
        }
    }

    public void deleteIfLocal(String url) {
        if (!StringUtils.hasText(url) || !url.startsWith("/uploads/")) {
            return;
        }
        String relative = url.substring("/uploads/".length());
        Path target = uploadRoot.resolve(relative).normalize();
        if (target.startsWith(uploadRoot)) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException ignored) {
                // Non-fatal cleanup failure
            }
        }
    }

    private String detectImageExtension(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("image/")) {
            throw new BadRequestException("Only image files (JPEG, PNG, WEBP, GIF) are allowed.");
        }

        byte[] header = new byte[12];
        int read;
        try (InputStream in = file.getInputStream()) {
            read = in.read(header);
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded file.");
        }
        if (read < 4) {
            throw new BadRequestException("Uploaded image file is corrupted or too small.");
        }

        // JPEG: FF D8 FF
        if ((header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        // PNG: 89 50 4E 47
        if ((header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G') {
            return "png";
        }
        // GIF: GIF8
        if (header[0] == 'G' && header[1] == 'I' && header[2] == 'F' && header[3] == '8') {
            return "gif";
        }
        // WEBP: RIFF....WEBP
        if (read >= 12 && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
            return "webp";
        }

        throw new BadRequestException("Unsupported or invalid image format. Allowed formats: JPEG, PNG, WEBP, GIF.");
    }
}
