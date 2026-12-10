package com.example.potla_vms.client.service;

import java.util.List;

import com.example.potla_vms.client.dto.ContactRequest;
import com.example.potla_vms.client.dto.ContactResponse;

public interface ClientContactService {

    List<ContactResponse> list(ClientAccess access);

    ContactResponse create(ClientAccess access, ContactRequest request);

    ContactResponse update(ClientAccess access, Long contactId, ContactRequest request);

    void delete(ClientAccess access, Long contactId);
}
