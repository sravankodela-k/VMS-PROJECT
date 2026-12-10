package com.example.potla_vms.common.response;

import java.time.Instant;
import java.util.Map;

/**
 * Standard API envelope (see "Standard API response examples" in the requirements).
 * Null fields are omitted from the JSON output (spring.jackson.default-property-inclusion=non_null).
 */
public record ApiResponse<T>(boolean success, String message, T data, String errorCode,
                             Map<String, String> errors, Instant timestamp) {

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, null, null, Instant.now());
    }

    public static <T> ApiResponse<T> ok(String message) {
        return new ApiResponse<>(true, message, null, null, null, Instant.now());
    }

    public static <T> ApiResponse<T> error(String errorCode, String message) {
        return new ApiResponse<>(false, message, null, errorCode, null, Instant.now());
    }

    public static <T> ApiResponse<T> validationError(String message, Map<String, String> errors) {
        return new ApiResponse<>(false, message, null, "VALIDATION_FAILED", errors, Instant.now());
    }
}
