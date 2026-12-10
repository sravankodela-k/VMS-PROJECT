package com.example.potla_vms.client.service;

import org.springframework.stereotype.Component;

import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.service.AccountAccessGuard;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.client.repository.ClientRepository;
import com.example.potla_vms.common.exception.ForbiddenOperationException;

/**
 * Users of a suspended client cannot sign in. Users of PENDING or REJECTED clients can, so they can follow their
 * registration, upload documents and resubmit; the requirement module (M4) will only allow APPROVED clients to hire.
 */
@Component
public class ClientAccountAccessGuard implements AccountAccessGuard {

    private final ClientRepository clientRepository;

    public ClientAccountAccessGuard(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    @Override
    public void assertCanSignIn(User user) {
        if (user.getClientId() == null) {
            return;
        }
        Client client = clientRepository.findById(user.getClientId()).orElse(null);
        if (client != null && client.getStatus() == ClientStatus.SUSPENDED) {
            throw new ForbiddenOperationException("CLIENT_SUSPENDED",
                    "Your company's account is suspended. Please contact the VMS team.");
        }
    }
}
