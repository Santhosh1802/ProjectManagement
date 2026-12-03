package com.Santhosh1802.ProjectManagement.attachment.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * S3-compatible object storage adapter (AWS S3 / Cloudflare R2 / MinIO) configured strictly
 * via environment variables (${APP_STORAGE_S3_*}). Never hardcodes credentials.
 */
@Component
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3CompatibleStorageProvider implements StorageProvider {

    private final String endpoint;
    private final String bucket;
    private final String bearerToken;
    private final HttpClient httpClient;

    public S3CompatibleStorageProvider(
            @Value("${app.storage.s3.endpoint:}") String endpoint,
            @Value("${app.storage.s3.bucket:}") String bucket,
            @Value("${app.storage.s3.access-token:}") String bearerToken
    ) {
        this.endpoint = endpoint != null ? endpoint.replaceAll("/+$", "") : "";
        this.bucket = bucket != null ? bucket.trim() : "";
        this.bearerToken = bearerToken != null ? bearerToken.trim() : "";
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public String providerId() {
        return "S3";
    }

    @Override
    public void store(String storageKey, InputStream data, long size, String contentType) throws IOException {
        assertConfigured();
        byte[] bytes = data.readAllBytes();
        HttpRequest.Builder req = HttpRequest.newBuilder()
                .uri(buildObjectUri(storageKey))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", contentType != null ? contentType : "application/octet-stream")
                .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes));
        applyAuth(req);
        sendChecked(req.build(), HttpResponse.BodyHandlers.discarding());
    }

    @Override
    public Resource load(String storageKey) throws IOException {
        assertConfigured();
        HttpRequest.Builder req = HttpRequest.newBuilder()
                .uri(buildObjectUri(storageKey))
                .timeout(Duration.ofSeconds(30))
                .GET();
        applyAuth(req);
        HttpResponse<byte[]> resp = sendChecked(req.build(), HttpResponse.BodyHandlers.ofByteArray());
        return new ByteArrayResource(resp.body());
    }

    @Override
    public void delete(String storageKey) throws IOException {
        assertConfigured();
        HttpRequest.Builder req = HttpRequest.newBuilder()
                .uri(buildObjectUri(storageKey))
                .timeout(Duration.ofSeconds(15))
                .DELETE();
        applyAuth(req);
        sendChecked(req.build(), HttpResponse.BodyHandlers.discarding());
    }

    private void assertConfigured() {
        if (endpoint.isEmpty() || bucket.isEmpty()) {
            throw new IllegalStateException("S3 storage provider requires app.storage.s3.endpoint and app.storage.s3.bucket");
        }
    }

    private URI buildObjectUri(String storageKey) {
        String normalizedKey = storageKey.startsWith("/") ? storageKey.substring(1) : storageKey;
        return URI.create(endpoint + "/" + bucket + "/" + normalizedKey);
    }

    private void applyAuth(HttpRequest.Builder builder) {
        if (!bearerToken.isEmpty()) {
            builder.header("Authorization", "Bearer " + bearerToken);
        }
    }

    private <T> HttpResponse<T> sendChecked(HttpRequest req, HttpResponse.BodyHandler<T> handler) throws IOException {
        try {
            HttpResponse<T> resp = httpClient.send(req, handler);
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw new IOException("S3 storage request failed with HTTP " + resp.statusCode());
            }
            return resp;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("S3 storage request interrupted", e);
        }
    }
}
