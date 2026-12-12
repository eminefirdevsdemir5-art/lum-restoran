package com.lume.desktop.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.lume.common.dto.ApiResponse;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

/**
 * JavaFX istemcisi ile Spring Boot backend arasında güvenli HTTP/JSON + JWT iletişim katmanı.
 * Masaüstü istemcisi MySQL veritabanına asla doğrudan bağlanmaz.
 */
public class ApiClient {

    private final String baseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private volatile String jwtToken;

    public ApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(6))
                .build();
        this.mapper = new ObjectMapper();
        this.mapper.registerModule(new JavaTimeModule());
        this.mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public String getBaseUrl() { return baseUrl; }
    public String getJwtToken() { return jwtToken; }
    public void setJwtToken(String jwtToken) { this.jwtToken = jwtToken; }
    public ObjectMapper getMapper() { return mapper; }

    public <T> T get(String path, TypeReference<ApiResponse<T>> typeRef) {
        return send("GET", path, null, typeRef);
    }

    public <T> T post(String path, Object body, TypeReference<ApiResponse<T>> typeRef) {
        return send("POST", path, body, typeRef);
    }

    public <T> T put(String path, Object body, TypeReference<ApiResponse<T>> typeRef) {
        return send("PUT", path, body, typeRef);
    }

    public byte[] getBytes(String path) {
        try {
            HttpRequest.Builder rb = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(30))
                    .GET();
            if (jwtToken != null && !jwtToken.isBlank()) {
                rb.header("Authorization", "Bearer " + jwtToken);
            }
            HttpResponse<byte[]> resp = httpClient.send(rb.build(), HttpResponse.BodyHandlers.ofByteArray());
            if (resp.statusCode() >= 400) {
                throw new RuntimeException("Sunucu hatası (" + resp.statusCode() + ")");
            }
            return resp.body();
        } catch (Exception ex) {
            throw new RuntimeException(ex.getMessage(), ex);
        }
    }

    public String uploadFile(String path, File file, String folder) {
        try {
            String boundary = "----LumeBoundary" + UUID.randomUUID().toString().replace("-", "");
            byte[] fileBytes = Files.readAllBytes(file.toPath());
            String mime = Files.probeContentType(file.toPath());
            if (mime == null) mime = "image/png";

            String part1 = "--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"folder\"\r\n\r\n" + folder + "\r\n"
                    + "--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"file\"; filename=\"" + file.getName() + "\"\r\n"
                    + "Content-Type: " + mime + "\r\n\r\n";
            String part2 = "\r\n--" + boundary + "--\r\n";

            byte[] p1 = part1.getBytes(StandardCharsets.UTF_8);
            byte[] p2 = part2.getBytes(StandardCharsets.UTF_8);
            byte[] full = new byte[p1.length + fileBytes.length + p2.length];
            System.arraycopy(p1, 0, full, 0, p1.length);
            System.arraycopy(fileBytes, 0, full, p1.length, fileBytes.length);
            System.arraycopy(p2, 0, full, p1.length + fileBytes.length, p2.length);

            HttpRequest.Builder rb = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(full));
            if (jwtToken != null) rb.header("Authorization", "Bearer " + jwtToken);

            HttpResponse<String> resp = httpClient.send(rb.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            ApiResponse<Map<String, String>> parsed = mapper.readValue(resp.body(), new TypeReference<>() {});
            if (!parsed.success() || resp.statusCode() >= 400) {
                throw new RuntimeException(parsed.message());
            }
            return parsed.data().get("path");
        } catch (Exception ex) {
            throw new RuntimeException("Görsel yüklenemedi: " + ex.getMessage(), ex);
        }
    }

    private <T> T send(String method, String path, Object body, TypeReference<ApiResponse<T>> typeRef) {
        try {
            HttpRequest.Builder rb = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(20))
                    .header("Accept", "application/json");
            if (jwtToken != null && !jwtToken.isBlank()) {
                rb.header("Authorization", "Bearer " + jwtToken);
            }
            if ("GET".equals(method)) {
                rb.GET();
            } else {
                String json = body == null ? "" : mapper.writeValueAsString(body);
                rb.header("Content-Type", "application/json");
                rb.method(method, HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
            }
            HttpResponse<String> resp = httpClient.send(rb.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.body() == null || resp.body().isBlank()) {
                if (resp.statusCode() >= 400) {
                    throw new RuntimeException("Sunucu hatası (" + resp.statusCode() + ")");
                }
                return null;
            }
            ApiResponse<T> apiResp = mapper.readValue(resp.body(), typeRef);
            if (!apiResp.success() || resp.statusCode() >= 400) {
                throw new RuntimeException(apiResp.message() != null ? apiResp.message() : "İşlem başarısız (" + resp.statusCode() + ")");
            }
            return apiResp.data();
        } catch (IOException ex) {
            throw new RuntimeException("Backend sunucusuna bağlanılamadı (" + baseUrl + "). Lütfen servisin çalıştığını kontrol edin.", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("İstek kesildi.", ex);
        }
    }

    public static String encode(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }
}
