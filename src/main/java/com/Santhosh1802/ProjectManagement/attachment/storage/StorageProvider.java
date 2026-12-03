package com.Santhosh1802.ProjectManagement.attachment.storage;

import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.InputStream;

/**
 * Pluggable object storage abstraction supporting local disk and S3-compatible providers
 * (AWS S3, Cloudflare R2, MinIO) without coupling domain services to a single backend.
 */
public interface StorageProvider {

    String providerId();

    void store(String storageKey, InputStream data, long size, String contentType) throws IOException;

    Resource load(String storageKey) throws IOException;

    void delete(String storageKey) throws IOException;
}
