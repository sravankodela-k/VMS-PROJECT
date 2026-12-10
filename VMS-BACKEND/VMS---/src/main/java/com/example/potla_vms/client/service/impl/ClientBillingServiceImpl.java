package com.example.potla_vms.client.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.client.dto.BillingConfigRequest;
import com.example.potla_vms.client.dto.BillingConfigResponse;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientBillingConfig;
import com.example.potla_vms.client.mapper.ClientMapper;
import com.example.potla_vms.client.repository.ClientBillingConfigRepository;
import com.example.potla_vms.client.repository.ClientRepository;
import com.example.potla_vms.client.service.ClientAccess;
import com.example.potla_vms.client.service.ClientBillingService;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.ResourceNotFoundException;

@Service
public class ClientBillingServiceImpl implements ClientBillingService {

    private final ClientRepository clientRepository;
    private final ClientBillingConfigRepository billingRepository;
    private final AuditLogService audit;

    public ClientBillingServiceImpl(ClientRepository clientRepository, ClientBillingConfigRepository billingRepository,
                                    AuditLogService audit) {
        this.clientRepository = clientRepository;
        this.billingRepository = billingRepository;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public BillingConfigResponse get(ClientAccess access) {
        findClient(access.clientId());
        return billingRepository.findByClient_Id(access.clientId())
                .map(ClientMapper::toBilling)
                .orElseGet(() -> new BillingConfigResponse(false, null, null, null, null, null, null, null, null,
                        null, null, 30, "INR", null));
    }

    @Override
    @Transactional
    public BillingConfigResponse save(ClientAccess access, BillingConfigRequest request) {
        Client client = findClient(access.clientId());
        access.assertCanModify(client);

        ClientBillingConfig config = billingRepository.findByClient_Id(client.getId()).orElseGet(() -> {
            ClientBillingConfig created = new ClientBillingConfig();
            created.setClient(client);
            return created;
        });
        config.setBillingName(request.billingName().trim());
        config.setAddressLine1(request.addressLine1().trim());
        config.setAddressLine2(ClientMapper.clean(request.addressLine2()));
        config.setCity(request.city().trim());
        config.setState(ClientMapper.clean(request.state()));
        config.setPostalCode(ClientMapper.clean(request.postalCode()));
        config.setCountry(request.country().trim());
        config.setBillingEmail(request.billingEmail().trim().toLowerCase());
        config.setBillingPhone(ClientMapper.clean(request.billingPhone()));
        config.setGstNumber(ClientMapper.cleanUpper(request.gstNumber()));
        config.setPaymentTermsDays(request.paymentTermsDays());
        config.setCurrency(request.currency());
        config.setInvoiceInstructions(ClientMapper.clean(request.invoiceInstructions()));
        ClientBillingConfig saved = billingRepository.save(config);

        audit.record("CLIENT", client.getId(), "BILLING_UPDATED", null, null, null);
        return ClientMapper.toBilling(saved);
    }

    private Client findClient(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CLIENT_NOT_FOUND", "Client not found."));
    }
}
