package com.krishisetu.desktop.state;

import com.krishisetu.desktop.model.ApiModels.UserSummary;

public final class SessionManager {
    private static String token;
    private static UserSummary currentUser;

    private SessionManager() {}

    public static void setSession(String jwt, UserSummary user) {
        token = jwt;
        currentUser = user;
    }

    public static void updateUser(UserSummary user) {
        currentUser = user;
    }

    public static void clear() {
        token = null;
        currentUser = null;
    }

    public static String getToken() { return token; }
    public static UserSummary getCurrentUser() { return currentUser; }
    public static boolean isLoggedIn() { return token != null && currentUser != null; }
    public static boolean isAdmin() { return currentUser != null && "ADMIN".equalsIgnoreCase(currentUser.role()); }
    public static boolean isFarmer() { return currentUser != null && "FARMER".equalsIgnoreCase(currentUser.role()); }
}
