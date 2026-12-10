package com.example.potla_vms.auth.service;

import java.time.LocalDate;

import org.springframework.data.domain.Pageable;

import com.example.potla_vms.auth.dto.LoginHistoryResponse;
import com.example.potla_vms.auth.entity.SecurityEventType;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.util.ClientInfo;

public interface LoginHistoryService {

    /** Appends a security event. Never pass passwords, tokens or OTPs in {@code details}. */
    void record(User user, String emailAttempted, SecurityEventType type, boolean success, ClientInfo client,
                String details);

    PageResponse<LoginHistoryResponse> forUser(Long userId, Pageable pageable);

    PageResponse<LoginHistoryResponse> search(Long userId, String email, SecurityEventType eventType,
                                              Boolean success, LocalDate from, LocalDate to, Pageable pageable);
}
