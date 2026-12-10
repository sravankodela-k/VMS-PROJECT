package com.example.potla_vms.common.security;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import com.example.potla_vms.common.response.ErrorResponseWriter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 401 for missing / invalid / expired credentials. */
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        Object attr = request.getAttribute(JwtAuthenticationFilter.ERROR_ATTRIBUTE);
        String code = attr != null ? attr.toString() : "UNAUTHENTICATED";
        String message = switch (code) {
            case "SESSION_EXPIRED" -> "Your session has expired. Please sign in again.";
            case "SESSION_REVOKED" -> "Your session was signed out. Please sign in again.";
            case "ACCOUNT_INACTIVE" -> "Your account is no longer active.";
            case "TOKEN_INVALID" -> "Your sign-in token is invalid. Please sign in again.";
            default -> "Authentication is required.";
        };
        ErrorResponseWriter.write(response, HttpServletResponse.SC_UNAUTHORIZED, code, message);
    }
}
