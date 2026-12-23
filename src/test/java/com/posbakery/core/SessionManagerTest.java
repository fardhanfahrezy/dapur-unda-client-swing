package com.posbakery.core;

import com.posbakery.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SessionManagerTest {
    @AfterEach
    void tearDown() {
        SessionManager.clear();
    }

    @Test
    void tracksAdminRoleAndClearsSession() {
        User admin = new User();
        admin.setId(1L);
        admin.setUsername("admin");
        admin.setRole("ADMIN");

        SessionManager.setSession("jwt-token", admin);
        assertEquals("jwt-token", SessionManager.getToken());
        assertTrue(SessionManager.isAdmin());

        User cashier = new User();
        cashier.setRole("CASHIER");
        SessionManager.setSession("jwt-cashier", cashier);
        assertFalse(SessionManager.isAdmin());

        SessionManager.clear();
        assertNull(SessionManager.getToken());
        assertNull(SessionManager.getCurrentUser());
        assertFalse(SessionManager.isAdmin());
    }
}
