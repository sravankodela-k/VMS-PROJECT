package com.example.potla_vms.client.service;

import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.common.exception.BusinessRuleException;

/**
 * Who is acting on which client: VMS staff (permission-checked) or a user of that same client company
 * ("Client: own profile"). Created only by {@link ClientAccessService}.
 */
public record ClientAccess(Long clientId, boolean staff, Long userId, String email) {

    /** A client's own users cannot change anything while the company is suspended. */
    public void assertCanModify(Client client) {
        if (!staff && client.getStatus() == ClientStatus.SUSPENDED) {
            throw new BusinessRuleException("CLIENT_SUSPENDED", "Your company is suspended. Please contact the VMS team.");
        }
    }
}
