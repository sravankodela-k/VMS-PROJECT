package com.vms.offer;

import com.vms.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/offers")
public class OfferController {

    private final OfferService offerService;

    public OfferController(OfferService offerService) {
        this.offerService = offerService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Offer>>> getAllOffers() {
        return ResponseEntity.ok(ApiResponse.success(offerService.getAllOffers()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Offer>> getOfferById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(offerService.getOfferById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Offer>> createOffer(@RequestBody Offer offer, Authentication auth) {
        String user = auth != null ? auth.getName() : "Client Admin";
        Offer created = offerService.createOffer(offer, user);
        return ResponseEntity.ok(ApiResponse.success("Offer created successfully", created));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<Offer>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        OfferStatus status = OfferStatus.valueOf(body.get("status").toUpperCase());
        String user = auth != null ? auth.getName() : "Approver";
        Offer updated = offerService.updateStatus(id, status, user);
        return ResponseEntity.ok(ApiResponse.success("Offer status updated", updated));
    }
}
