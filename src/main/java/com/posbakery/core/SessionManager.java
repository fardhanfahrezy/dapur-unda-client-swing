package com.posbakery.core;

import com.posbakery.model.User;

public final class SessionManager {
    private static String token;
    private static User currentUser;

    private SessionManager() {
    }

    public static void setSession(String jwtToken, User user) {
        token = jwtToken;
        currentUser = user;
    }

    public static String getToken() {
        return token;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static boolean isAdmin() {
        return currentUser != null && "ADMIN".equalsIgnoreCase(currentUser.getRole());
    }

    public static void clear() {
        token = null;
        currentUser = null;
    }
}
