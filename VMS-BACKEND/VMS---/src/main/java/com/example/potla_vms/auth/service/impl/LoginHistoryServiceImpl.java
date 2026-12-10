package com.example.potla_vms.auth.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.auth.dto.LoginHistoryResponse;
import com.example.potla_vms.auth.entity.LoginHistory;
import com.example.potla_vms.auth.entity.SecurityEventType;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.mapper.AuthMapper;
import com.example.potla_vms.auth.repository.LoginHistoryRepository;
import com.example.potla_vms.auth.service.LoginHistoryService;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.util.ClientInfo;

import jakarta.persistence.criteria.Predicate;

@Service
public class LoginHistoryServiceImpl implements LoginHistoryService {

    private final LoginHistoryRepository repository;

    public LoginHistoryServiceImpl(LoginHistoryRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void record(User user, String emailAttempted, SecurityEventType type, boolean success, ClientInfo client,
                       String details) {
        LoginHistory h = new LoginHistory();
        h.setUser(user);
        String email = emailAttempted != null ? emailAttempted : (user != null ? user.getEmail() : "unknown");
        h.setEmailAttempted(truncate(email, 255));
        h.setEventType(type);
        h.setSuccess(success);
        if (client != null) {
            h.setIpAddress(truncate(client.ipAddress(), 45));
            h.setUserAgent(truncate(client.userAgent(), 512));
        }
        h.setDetails(truncate(details, 255));
        h.setCreatedAt(Instant.now());
        repository.save(h);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<LoginHistoryResponse> forUser(Long userId, Pageable pageable) {
        return PageResponse.of(repository.findByUser_Id(userId, pageable).map(AuthMapper::toHistoryResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<LoginHistoryResponse> search(Long userId, String email, SecurityEventType eventType,
                                                     Boolean success, LocalDate from, LocalDate to, Pageable pageable) {
        Specification<LoginHistory> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (userId != null) {
                p.add(cb.equal(root.get("user").get("id"), userId));
            }
            if (email != null && !email.isBlank()) {
                p.add(cb.like(cb.lower(root.get("emailAttempted")), "%" + email.trim().toLowerCase() + "%"));
            }
            if (eventType != null) {
                p.add(cb.equal(root.get("eventType"), eventType));
            }
            if (success != null) {
                p.add(cb.equal(root.get("success"), success));
            }
            if (from != null) {
                p.add(cb.greaterThanOrEqualTo(root.<Instant>get("createdAt"), from.atStartOfDay(ZoneOffset.UTC).toInstant()));
            }
            if (to != null) {
                p.add(cb.lessThan(root.<Instant>get("createdAt"), to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        Page<LoginHistoryResponse> page = repository.findAll(spec, pageable).map(AuthMapper::toHistoryResponse);
        return PageResponse.of(page);
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
