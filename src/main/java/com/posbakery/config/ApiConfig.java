package com.posbakery.config;

public final class ApiConfig {
    public static final String BASE_URL = System.getProperty("pos.api.url", "http://127.0.0.1:8000/api/v1");
    public static final String WS_URL = System.getProperty("pos.ws.url", "ws://127.0.0.1:8080");

    private ApiConfig() {
    }
}
