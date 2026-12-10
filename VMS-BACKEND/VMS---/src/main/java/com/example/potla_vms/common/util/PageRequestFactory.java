package com.example.potla_vms.common.util;

import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.example.potla_vms.common.exception.BusinessRuleException;

/** Builds a Pageable from request parameters; only whitelisted sort fields are accepted. */
public final class PageRequestFactory {

    public static final int MAX_PAGE_SIZE = 100;

    private PageRequestFactory() {
    }

    /**
     * @param sort "field" or "field,asc|desc" (may be null)
     */
    public static Pageable of(int page, int size, String sort, Set<String> allowedFields, Sort defaultSort) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Sort resolved = defaultSort;
        if (sort != null && !sort.isBlank()) {
            String[] parts = sort.split(",");
            String field = parts[0].trim();
            if (!allowedFields.contains(field)) {
                throw new BusinessRuleException("INVALID_SORT_FIELD", "Cannot sort by '" + field + "'.");
            }
            boolean desc = parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim());
            resolved = Sort.by(desc ? Sort.Direction.DESC : Sort.Direction.ASC, field);
        }
        return PageRequest.of(safePage, safeSize, resolved);
    }
}
