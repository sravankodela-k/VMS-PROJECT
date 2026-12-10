package com.example.potla_vms.client.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.client.dto.ContactRequest;
import com.example.potla_vms.client.dto.ContactResponse;
import com.example.potla_vms.client.service.ClientAccessService;
import com.example.potla_vms.client.service.ClientContactService;
import com.example.potla_vms.common.response.ApiResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/clients/{ref}/contacts")
public class ClientContactController {

    private final ClientAccessService access;
    private final ClientContactService contactService;

    public ClientContactController(ClientAccessService access, ClientContactService contactService) {
        this.access = access;
        this.contactService = contactService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ContactResponse>>> list(@PathVariable String ref) {
        return ResponseEntity.ok(ApiResponse.ok("Contacts loaded", contactService.list(access.forRead(ref))));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ContactResponse>> create(@PathVariable String ref,
                                                               @Valid @RequestBody ContactRequest request) {
        return ResponseEntity.status(201).body(ApiResponse.ok("Contact added",
                contactService.create(access.forWrite(ref), request)));
    }

    @PutMapping("/{contactId}")
    public ResponseEntity<ApiResponse<ContactResponse>> update(@PathVariable String ref, @PathVariable Long contactId,
                                                               @Valid @RequestBody ContactRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Contact updated",
                contactService.update(access.forWrite(ref), contactId, request)));
    }

    @DeleteMapping("/{contactId}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String ref, @PathVariable Long contactId) {
        contactService.delete(access.forWrite(ref), contactId);
        return ResponseEntity.ok(ApiResponse.ok("Contact deleted"));
    }
}
