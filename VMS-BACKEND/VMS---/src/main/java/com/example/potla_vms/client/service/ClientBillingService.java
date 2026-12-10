package com.example.potla_vms.client.service;

import com.example.potla_vms.client.dto.BillingConfigRequest;
import com.example.potla_vms.client.dto.BillingConfigResponse;

public interface ClientBillingService {

    BillingConfigResponse get(ClientAccess access);

    BillingConfigResponse save(ClientAccess access, BillingConfigRequest request);
}
