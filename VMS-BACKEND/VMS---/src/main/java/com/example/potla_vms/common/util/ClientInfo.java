package com.example.potla_vms.common.util;

import jakarta.servlet.http.HttpServletRequest;

/** IP address and user agent of the caller (used for sessions and login history). */
public record ClientInfo(String ipAddress, String userAgent) {

    public static ClientInfo from(HttpServletRequest request) {
        String ua = request.getHeader("User-Agent");
        if (ua != null && ua.length() > 512) {
            ua = ua.substring(0, 512);
        }
        return new ClientInfo(request.getRemoteAddr(), ua);
    }
}
