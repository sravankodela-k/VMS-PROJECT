package com.example.potla_vms.client.service;

import java.util.List;

import org.springframework.data.domain.Pageable;

import com.example.potla_vms.client.dto.ClientProfileRequest;
import com.example.potla_vms.client.dto.ClientResponse;
import com.example.potla_vms.client.dto.ClientSummaryResponse;
import com.example.potla_vms.common.audit.AuditLogResponse;
import com.example.potla_vms.common.response.PageResponse;

public interface ClientService {

    PageResponse<ClientSummaryResponse> search(String query, String status, Pageable pageable);

    ClientResponse get(ClientAccess access);

    ClientResponse updateProfile(ClientAccess access, ClientProfileRequest request);

    ClientResponse approve(Long clientId);

    ClientResponse reject(Long clientId, String reason);

    ClientResponse suspend(Long clientId, String reason);

    ClientResponse activate(Long clientId);

    /** A rejected client corrects its details and sends them for review again. */
    ClientResponse resubmit(ClientAccess access);

    List<AuditLogResponse> statusHistory(ClientAccess access);
}
