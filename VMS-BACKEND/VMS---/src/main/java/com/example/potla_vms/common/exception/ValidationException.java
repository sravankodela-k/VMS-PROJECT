package com.example.potla_vms.common.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;

/** Field-level validation failure returned as HTTP 400 with the standard VALIDATION_FAILED envelope. */
public class ValidationException extends ApiException {

    private final Map<String, String> errors;

    public ValidationException(String message, Map<String, String> errors) {
        super(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", message);
        this.errors = errors == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(errors));
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
