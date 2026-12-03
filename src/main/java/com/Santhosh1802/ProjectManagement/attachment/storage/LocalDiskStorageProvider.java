package com.Santhosh1802.ProjectManagement.attachment.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@Component
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalDiskStorageProvider implements StorageProvider {

    private final Path uploadRoot;

    public LocalDiskStorageProvider(
            @Value("${app.storage.upload-dir:target/uploads}") String uploadDir
    ) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public String providerId() {
        return "LOCAL";
    }

    @Override
    public void store(String storageKey, InputStream data, long size, String contentType) throws IOException {
        Path targetPath = resolveSafePath(storageKey);
        Files.createDirectories(targetPath.getParent());
        Files.copy(data, targetPath, StandardCopyOption.REPLACE_EXISTING);
    }

    @Override
    public Resource load(String storageKey) throws IOException {
        Path filePath = resolveSafePath(storageKey);
        if (!Files.exists(filePath)) {
            throw new IllegalArgumentException("Attachment file not found on storage");
        }
        return new UrlResource(filePath.toUri());
    }

    @Override
    public void delete(String storageKey) throws IOException {
        Path filePath = resolveSafePath(storageKey);
        Files.deleteIfExists(filePath);
    }

    private Path resolveSafePath(String storageKey) {
        Path target = uploadRoot.resolve(storageKey).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new IllegalArgumentException("Invalid file path");
        }
        return target;
    }
}
