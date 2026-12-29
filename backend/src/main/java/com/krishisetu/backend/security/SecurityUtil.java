package com.krishisetu.backend.security;

import com.krishisetu.backend.entity.Role;
import com.krishisetu.backend.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtil {

    private SecurityUtil() {}

    public static CurrentUser requireCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CurrentUser user)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication is required.");
        }
        return user;
    }

    public static boolean isAdmin(CurrentUser user) {
        return user != null && user.role() == Role.ADMIN;
    }

    public static void requireOwnerOrAdmin(CurrentUser user, Long ownerUserId) {
        if (!isAdmin(user) && !user.id().equals(ownerUserId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You can only access your own records.");
        }
    }
}
