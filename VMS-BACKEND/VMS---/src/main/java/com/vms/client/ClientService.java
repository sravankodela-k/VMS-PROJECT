package com.vms.client;

import com.vms.audit.AuditLogService;
import com.vms.notification.NotificationService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ClientService {

    private final ClientRepository clientRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public ClientService(ClientRepository clientRepository,
                         AuditLogService auditLogService,
                         NotificationService notificationService) {
        this.clientRepository = clientRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    public List<Client> getAllClients() {
        return clientRepository.findAll();
    }

    public Client getClientById(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Client not found with id: " + id));
    }

    public Client createClient(Client client, String performedBy) {
        client.setStatus("PENDING");
        Client saved = clientRepository.save(client);
        auditLogService.log("CLIENT_REGISTERED", "Client", saved.getId(), performedBy, "Registered new client: " + saved.getCompanyName());
        notificationService.notifyRole("SUPER_ADMIN", "New Client Registration", "Client " + saved.getCompanyName() + " submitted registration.");
        return saved;
    }

    public Client updateStatus(Long id, String status, String reason, String performedBy) {
        Client client = getClientById(id);
        client.setStatus(status);
        if ("REJECTED".equalsIgnoreCase(status) || "SUSPENDED".equalsIgnoreCase(status)) {
            client.setRejectionReason(reason);
        }
        Client updated = clientRepository.save(client);
        auditLogService.log("CLIENT_STATUS_UPDATED", "Client", updated.getId(), performedBy, "Status changed to " + status + (reason != null ? " Reason: " + reason : ""));
        notificationService.notifyRole("CLIENT_ADMIN", "Client Status Updated", "Client " + client.getCompanyName() + " status changed to " + status);
        return updated;
    }
}
