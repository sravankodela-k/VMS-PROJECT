package com.example.potla_vms.client.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.client.dto.ContactRequest;
import com.example.potla_vms.client.dto.ContactResponse;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientContact;
import com.example.potla_vms.client.mapper.ClientMapper;
import com.example.potla_vms.client.repository.ClientContactRepository;
import com.example.potla_vms.client.repository.ClientRepository;
import com.example.potla_vms.client.service.ClientAccess;
import com.example.potla_vms.client.service.ClientContactService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;

@Service
public class ClientContactServiceImpl implements ClientContactService {

    private final ClientRepository clientRepository;
    private final ClientContactRepository contactRepository;

    public ClientContactServiceImpl(ClientRepository clientRepository, ClientContactRepository contactRepository) {
        this.clientRepository = clientRepository;
        this.contactRepository = contactRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContactResponse> list(ClientAccess access) {
        findClient(access.clientId());
        return contactRepository.findByClient_IdOrderByPrimaryContactDescNameAsc(access.clientId()).stream()
                .map(ClientMapper::toContact).toList();
    }

    @Override
    @Transactional
    public ContactResponse create(ClientAccess access, ContactRequest request) {
        Client client = findClient(access.clientId());
        access.assertCanModify(client);

        boolean first = contactRepository.findByClient_IdOrderByPrimaryContactDescNameAsc(client.getId()).isEmpty();
        boolean primary = request.primaryContact() || first;
        if (primary) {
            clearPrimary(client.getId(), null);
        }
        ClientContact contact = new ClientContact();
        contact.setClient(client);
        apply(contact, request);
        contact.setPrimaryContact(primary);
        return ClientMapper.toContact(contactRepository.save(contact));
    }

    @Override
    @Transactional
    public ContactResponse update(ClientAccess access, Long contactId, ContactRequest request) {
        Client client = findClient(access.clientId());
        access.assertCanModify(client);
        ClientContact contact = findContact(client.getId(), contactId);

        if (request.primaryContact()) {
            clearPrimary(client.getId(), contact.getId());
            contact.setPrimaryContact(true);
        } else if (contact.isPrimaryContact()) {
            throw new BusinessRuleException("PRIMARY_CONTACT_REQUIRED",
                    "A company needs a primary contact. Mark another contact as primary instead.");
        }
        apply(contact, request);
        return ClientMapper.toContact(contactRepository.save(contact));
    }

    @Override
    @Transactional
    public void delete(ClientAccess access, Long contactId) {
        Client client = findClient(access.clientId());
        access.assertCanModify(client);
        ClientContact contact = findContact(client.getId(), contactId);
        if (contact.isPrimaryContact()) {
            throw new BusinessRuleException("PRIMARY_CONTACT_REQUIRED",
                    "The primary contact cannot be deleted. Mark another contact as primary first.");
        }
        contactRepository.delete(contact);
    }

    private void clearPrimary(Long clientId, Long exceptContactId) {
        for (ClientContact c : contactRepository.findByClient_IdOrderByPrimaryContactDescNameAsc(clientId)) {
            if (c.isPrimaryContact() && !c.getId().equals(exceptContactId)) {
                c.setPrimaryContact(false);
                contactRepository.save(c);
            }
        }
    }

    private void apply(ClientContact contact, ContactRequest request) {
        contact.setContactType(request.contactType());
        contact.setName(request.name().trim());
        contact.setDesignation(ClientMapper.clean(request.designation()));
        contact.setEmail(request.email().trim().toLowerCase());
        contact.setPhone(request.phone().trim());
    }

    private Client findClient(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CLIENT_NOT_FOUND", "Client not found."));
    }

    private ClientContact findContact(Long clientId, Long contactId) {
        return contactRepository.findByIdAndClient_Id(contactId, clientId)
                .orElseThrow(() -> new ResourceNotFoundException("CONTACT_NOT_FOUND", "Contact not found."));
    }
}
