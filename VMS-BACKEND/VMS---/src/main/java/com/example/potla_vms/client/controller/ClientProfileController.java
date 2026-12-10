package com.example.potla_vms.client.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.client.dto.BillingConfigRequest;
import com.example.potla_vms.client.dto.BillingConfigResponse;
import com.example.potla_vms.client.dto.ClientProfileRequest;
import com.example.potla_vms.client.dto.ClientResponse;
import com.example.potla_vms.client.service.ClientAccessService;
import com.example.potla_vms.client.service.ClientBillingService;
import com.example.potla_vms.client.service.ClientService;
import com.example.potla_vms.common.audit.AuditLogResponse;
import com.example.potla_vms.common.response.ApiResponse;

import jakarta.validation.Valid;

/**
 * Company profile, billing configuration and status history. {ref} is a client id (VMS staff) or "me"
 * (a user of that client). Authorization is resolved by {@link ClientAccessService}.
 */
@RestController
@RequestMapping("/api/clients/{ref}")
public class ClientProfileController {

    private final ClientAccessService access;
    private final ClientService clientService;
    private final ClientBillingService billingService;

    public ClientProfileController(ClientAccessService access, ClientService clientService,
                                   ClientBillingService billingService) {
        this.access = access;
        this.clientService = clientService;
        this.billingService = billingService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<ClientResponse>> get(@PathVariable String ref) {
        return ResponseEntity.ok(ApiResponse.ok("Client loaded", clientService.get(access.forRead(ref))));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<ClientResponse>> update(@PathVariable String ref,
                                                              @Valid @RequestBody ClientProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Company profile updated",
                clientService.updateProfile(access.forWrite(ref), request)));
    }

    @PostMapping("/resubmit")
    public ResponseEntity<ApiResponse<ClientResponse>> resubmit(@PathVariable String ref) {
        return ResponseEntity.ok(ApiResponse.ok("Resubmitted for review", clientService.resubmit(access.forWrite(ref))));
    }

    @GetMapping("/status-history")
    public ResponseEntity<ApiResponse<List<AuditLogResponse>>> statusHistory(@PathVariable String ref) {
        return ResponseEntity.ok(ApiResponse.ok("Status history loaded", clientService.statusHistory(access.forRead(ref))));
    }

    @GetMapping("/billing")
    public ResponseEntity<ApiResponse<BillingConfigResponse>> billing(@PathVariable String ref) {
        return ResponseEntity.ok(ApiResponse.ok("Billing configuration loaded", billingService.get(access.forRead(ref))));
    }

    @PutMapping("/billing")
    public ResponseEntity<ApiResponse<BillingConfigResponse>> saveBilling(@PathVariable String ref,
                                                                          @Valid @RequestBody BillingConfigRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Billing configuration saved",
                billingService.save(access.forWrite(ref), request)));
    }
}
