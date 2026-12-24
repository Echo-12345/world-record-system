package com.example.javaproject.security;

import com.example.javaproject.exception.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class SecurityUtil {

    public static Long currentUserId() {
        return currentUser().getUserId();
    }

    public static String currentRole() {
        return currentUser().getRole();
    }

    private static AuthUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthUser user) {
            return user;
        }
        throw new BusinessException("未登录或登录已失效");
    }
}
