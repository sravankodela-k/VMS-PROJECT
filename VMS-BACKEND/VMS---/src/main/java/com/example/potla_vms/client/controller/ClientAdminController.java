package com.example.potla_vms.client.controller;

import java.util.Set;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.client.dto.ClientResponse;
import com.example.potla_vms.client.dto.ClientSummaryResponse;
import com.example.potla_vms.client.dto.StatusReasonRequest;
import com.example.potla_vms.client.service.ClientService;
import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.util.PageRequestFactory;

import jakarta.validation.Valid;

/** VMS staff: list clients and decide on them (approve / reject / suspend / reactivate). */
@RestController
@RequestMapping("/api/clients")
public class ClientAdminController {

    private static final Set<String> SORT_FIELDS = Set.of("id", "companyName", "status", "submittedAt", "createdAt");

    private final ClientService clientService;

    public ClientAdminController(ClientService clientService) {
        this.clientService = clientService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CLIENT_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<ClientSummaryResponse>>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort) {
        Pageable pageable = PageRequestFactory.of(page, size, sort, SORT_FIELDS, Sort.by(Sort.Direction.DESC, "submittedAt"));
        return ResponseEntity.ok(ApiResponse.ok("Clients loaded", clientService.search(q, status, pageable)));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('CLIENT_REVIEW')")
    public ResponseEntity<ApiResponse<ClientResponse>> approve(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Client approved", clientService.approve(id)));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('CLIENT_REVIEW')")
    public ResponseEntity<ApiResponse<ClientResponse>> reject(@PathVariable Long id,
                                                              @Valid @RequestBody StatusReasonRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Client rejected", clientService.reject(id, request.reason())));
    }

    @PostMapping("/{id}/suspend")
    @PreAuthorize("hasAuthority('CLIENT_STATUS')")
    public ResponseEntity<ApiResponse<ClientResponse>> suspend(@PathVariable Long id,
                                                               @Valid @RequestBody StatusReasonRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Client suspended", clientService.suspend(id, request.reason())));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('CLIENT_STATUS')")
    public ResponseEntity<ApiResponse<ClientResponse>> activate(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Client reactivated", clientService.activate(id)));
    }
}
