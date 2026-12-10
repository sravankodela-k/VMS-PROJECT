package com.example.potla_vms.auth.controller;

import java.net.URI;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.auth.dto.PermissionCreateRequest;
import com.example.potla_vms.auth.dto.PermissionResponse;
import com.example.potla_vms.auth.dto.PermissionUpdateRequest;
import com.example.potla_vms.auth.service.PermissionService;
import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.util.PageRequestFactory;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/permissions")
public class PermissionController {

    private static final Set<String> SORT_FIELDS = Set.of("id", "code", "module");

    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PERMISSION_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<PermissionResponse>>> search(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort) {
        Pageable pageable = PageRequestFactory.of(page, size, sort, SORT_FIELDS, Sort.by("module", "code"));
        return ResponseEntity.ok(ApiResponse.ok("Permissions loaded", permissionService.search(q, pageable)));
    }

    /** Unpaginated list, used by the role-permission mapping screen. */
    @GetMapping("/all")
    @PreAuthorize("hasAnyAuthority('PERMISSION_VIEW', 'ROLE_PERMISSION_ASSIGN')")
    public ResponseEntity<ApiResponse<List<PermissionResponse>>> listAll() {
        return ResponseEntity.ok(ApiResponse.ok("Permissions loaded", permissionService.listAll()));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PERMISSION_MANAGE')")
    public ResponseEntity<ApiResponse<PermissionResponse>> create(@Valid @RequestBody PermissionCreateRequest request) {
        PermissionResponse created = permissionService.create(request);
        return ResponseEntity.created(URI.create("/api/permissions/" + created.id()))
                .body(ApiResponse.ok("Permission created", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PERMISSION_MANAGE')")
    public ResponseEntity<ApiResponse<PermissionResponse>> update(@PathVariable Long id,
                                                                  @Valid @RequestBody PermissionUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Permission updated", permissionService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PERMISSION_MANAGE')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        permissionService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Permission deleted"));
    }
}
