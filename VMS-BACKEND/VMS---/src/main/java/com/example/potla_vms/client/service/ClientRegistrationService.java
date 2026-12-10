package com.example.potla_vms.client.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.client.dto.ClientRegistrationRequest;
import com.example.potla_vms.client.dto.RegistrationConfigResponse;
import com.example.potla_vms.client.dto.RegistrationResponse;
import com.example.potla_vms.common.util.ClientInfo;

public interface ClientRegistrationService {

    /** Public self-registration: creates the client (PENDING), its administrator user and the uploaded documents. */
    RegistrationResponse register(ClientRegistrationRequest request, List<MultipartFile> files,
                                  List<String> documentTypes, ClientInfo client);

    RegistrationConfigResponse config();
}
