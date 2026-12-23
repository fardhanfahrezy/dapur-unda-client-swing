package com.posbakery.controller;

import com.posbakery.api.ApiClient;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthControllerTest {
    @Test
    void rejectsBlankCredentialsBeforeNetworkCall() {
        AuthController controller = new AuthController(new ApiClient("http://127.0.0.1:1"));
        AtomicReference<String> err = new AtomicReference<>();

        controller.login("   ", "", user -> fail("Should not succeed"), err::set);
        assertEquals("Username dan password wajib diisi.", err.get());
    }
}
