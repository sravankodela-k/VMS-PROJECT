package com.example.potla_vms.vendor.controller;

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

import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.common.util.ClientInfo;
import com.example.potla_vms.vendor.dto.VendorRegistrationConfigResponse;
import com.example.potla_vms.vendor.dto.VendorRegistrationRequest;
import com.example.potla_vms.vendor.dto.VendorRegistrationResponse;
import com.example.potla_vms.vendor.service.VendorRegistrationService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/** Public endpoints: a staffing agency registers itself (workflow 9.2). */
@RestController
@RequestMapping("/api/vendors")
public class VendorRegistrationController {

    private final VendorRegistrationService registrationService;

    public VendorRegistrationController(VendorRegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/registration-config")
    public ResponseEntity<ApiResponse<VendorRegistrationConfigResponse>> config() {
        return ResponseEntity.ok(ApiResponse.ok("Registration rules", registrationService.config()));
    }

    /** Multipart: part "data" = JSON VendorRegistrationRequest; repeated parts "files" and "documentTypes" (same order). */
    @PostMapping(value = "/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<VendorRegistrationResponse>> register(
            @Valid @RequestPart("data") VendorRegistrationRequest data,
            @RequestPart(value = "files", required = false) List<MultipartFile> files,
            @RequestParam(value = "documentTypes", required = false) List<String> documentTypes,
            HttpServletRequest http) {
        VendorRegistrationResponse response = registrationService.register(data, files, documentTypes, ClientInfo.from(http));
        return ResponseEntity.status(201).body(ApiResponse.ok(
                "Registration received. Your agency is pending verification.", response));
    }
}
