package com.lume.backend.security;

import com.lume.backend.exception.LumeBusinessException;
import com.lume.common.enums.RoleName;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {}

    public static LumeUserDetails currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof LumeUserDetails details) {
            return details;
        }
        throw new LumeBusinessException("Oturum bulunamadı. Lütfen giriş yapın.", HttpStatus.UNAUTHORIZED);
    }

    public static LumeUserDetails currentUserOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof LumeUserDetails details) {
            return details;
        }
        return null;
    }

    public static boolean hasRole(RoleName role) {
        LumeUserDetails u = currentUserOrNull();
        return u != null && u.getPrimaryRole() == role;
    }
}
