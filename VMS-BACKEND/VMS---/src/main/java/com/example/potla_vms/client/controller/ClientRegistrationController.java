package com.example.potla_vms.client.controller;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.client.dto.ClientRegistrationRequest;
import com.example.potla_vms.client.dto.RegistrationConfigResponse;
import com.example.potla_vms.client.dto.RegistrationResponse;
import com.example.potla_vms.client.service.ClientRegistrationService;
import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.common.util.ClientInfo;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/** Public endpoints: a company registers itself (workflow 9.1). */
@RestController
@RequestMapping("/api/clients")
public class ClientRegistrationController {

    private final ClientRegistrationService registrationService;

    public ClientRegistrationController(ClientRegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/registration-config")
    public ResponseEntity<ApiResponse<RegistrationConfigResponse>> config() {
        return ResponseEntity.ok(ApiResponse.ok("Registration rules", registrationService.config()));
    }

    /**
     * Multipart request: part "data" = JSON ClientRegistrationRequest; repeated parts "files" and "documentTypes"
     * (same order) carry the KYC documents.
     */
    @PostMapping(value = "/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<RegistrationResponse>> register(
            @Valid @RequestPart("data") ClientRegistrationRequest data,
            @RequestPart(value = "files", required = false) List<MultipartFile> files,
            @RequestParam(value = "documentTypes", required = false) List<String> documentTypes,
            HttpServletRequest http) {
        RegistrationResponse response = registrationService.register(data, files, documentTypes, ClientInfo.from(http));
        return ResponseEntity.status(201).body(ApiResponse.ok(
                "Registration received. Your company is pending verification.", response));
    }
}
