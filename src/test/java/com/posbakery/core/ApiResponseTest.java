package com.posbakery.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class ApiResponseTest {
    @Test
    void parsesSuccessEnvelope() throws Exception {
        String json = "{\"success\":true,\"message\":\"OK\",\"data\":{\"id\":1}}";
        ApiResponse resp = new ObjectMapper().readValue(json, ApiResponse.class);
        assertTrue(resp.isSuccess());
        assertEquals("OK", resp.getMessage());
        assertEquals(1, resp.getData().path("id").asInt());
    }

    @Test
    void parsesErrorEnvelope() throws Exception {
        String json = "{\"success\":false,\"message\":\"Stok tidak cukup\"}";
        ApiResponse resp = new ObjectMapper().readValue(json, ApiResponse.class);
        assertFalse(resp.isSuccess());
        assertEquals("Stok tidak cukup", resp.getMessage());
    }
}
