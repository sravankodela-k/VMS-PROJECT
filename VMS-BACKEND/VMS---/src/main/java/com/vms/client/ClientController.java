package com.vms.client;

import com.vms.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/clients")
public class ClientController {

    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Client>>> getAllClients() {
        return ResponseEntity.ok(ApiResponse.success(clientService.getAllClients()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Client>> getClientById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(clientService.getClientById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Client>> createClient(@RequestBody Client client, Authentication auth) {
        String user = auth != null ? auth.getName() : "Anonymous";
        Client created = clientService.createClient(client, user);
        return ResponseEntity.ok(ApiResponse.success("Client registered successfully", created));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<Client>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        String status = body.get("status");
        String reason = body.get("reason");
        String user = auth != null ? auth.getName() : "Admin";
        Client updated = clientService.updateStatus(id, status, reason, user);
        return ResponseEntity.ok(ApiResponse.success("Client status updated successfully", updated));
    }
}
