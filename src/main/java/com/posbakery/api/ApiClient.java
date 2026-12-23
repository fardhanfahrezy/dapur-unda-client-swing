package com.posbakery.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.posbakery.config.ApiConfig;
import com.posbakery.core.ApiResponse;
import com.posbakery.core.SessionManager;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class ApiClient {
    private final HttpClient http;
    private final ObjectMapper mapper;
    private final String baseUrl;

    public ApiClient() {
        this(ApiConfig.BASE_URL);
    }

    public ApiClient(String baseUrl) {
        this.baseUrl = baseUrl;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.mapper = new ObjectMapper();
    }

    public ObjectMapper mapper() {
        return mapper;
    }

    public ApiResponse get(String path) throws IOException, InterruptedException {
        return send(requestBuilder(path).GET().build());
    }

    public byte[] getBytes(String path) throws IOException, InterruptedException {
        HttpRequest req = requestBuilder(path).GET().build();
        HttpResponse<byte[]> resp = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
        if (resp.statusCode() >= 400) {
            throw new IOException("Gagal mengunduh berkas (HTTP " + resp.statusCode() + ")");
        }
        return resp.body();
    }

    public ApiResponse post(String path, Object body) throws IOException, InterruptedException {
        String json = mapper.writeValueAsString(body);
        return send(requestBuilder(path)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build());
    }

    public ApiResponse put(String path, Object body) throws IOException, InterruptedException {
        String json = mapper.writeValueAsString(body);
        return send(requestBuilder(path)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build());
    }

    public ApiResponse patch(String path, Object body) throws IOException, InterruptedException {
        String json = mapper.writeValueAsString(body);
        return send(requestBuilder(path)
                .header("Content-Type", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.ofString(json))
                .build());
    }

    public ApiResponse delete(String path) throws IOException, InterruptedException {
        return send(requestBuilder(path).DELETE().build());
    }

    private HttpRequest.Builder requestBuilder(String path) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json");
        String token = SessionManager.getToken();
        if (token != null && !token.isBlank()) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    private ApiResponse send(HttpRequest req) throws IOException, InterruptedException {
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        String body = resp.body() == null ? "" : resp.body();
        try {
            ApiResponse apiResponse = mapper.readValue(body, ApiResponse.class);
            if (resp.statusCode() >= 400 && apiResponse.isSuccess()) {
                apiResponse.setSuccess(false);
            }
            return apiResponse;
        } catch (Exception parseError) {
            ApiResponse fallback = new ApiResponse();
            fallback.setSuccess(false);
            fallback.setMessage("Respons server tidak valid (HTTP " + resp.statusCode() + ").");
            return fallback;
        }
    }
}
