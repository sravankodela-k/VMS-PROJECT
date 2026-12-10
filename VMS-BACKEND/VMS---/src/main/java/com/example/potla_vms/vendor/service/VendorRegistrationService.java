package com.example.potla_vms.vendor.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.common.util.ClientInfo;
import com.example.potla_vms.vendor.dto.VendorRegistrationConfigResponse;
import com.example.potla_vms.vendor.dto.VendorRegistrationRequest;
import com.example.potla_vms.vendor.dto.VendorRegistrationResponse;

public interface VendorRegistrationService {

    VendorRegistrationResponse register(VendorRegistrationRequest request, List<MultipartFile> files,
                                        List<String> documentTypes, ClientInfo client);

    VendorRegistrationConfigResponse config();
}
