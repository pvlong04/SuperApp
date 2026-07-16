package org.example.supperapp.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.net.Authenticator;
import java.util.UUID;

public final class SecurityUtils {
    private SecurityUtils() {
    }

    public static CustomUserDetails getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails) {
            return CustomUserDetails.builder()
                    .userId(((CustomUserDetails) auth.getPrincipal()).getUserId())
                    .build();
        }
        return null;
    }

    public static UUID getCurrentUserId() throws IllegalAccessException {
        CustomUserDetails user = getCurrentUser();
        if (user == null) throw new IllegalAccessException("No authenticated user found");
        return user.getUserId();
    }

    public static UUID getCurrentSessionId() {
        CustomUserDetails user = getCurrentUser();
        return user != null ? user.getSessionId() : null;
    }
}
