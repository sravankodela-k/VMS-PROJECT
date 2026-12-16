package com.vms.vendor;

import com.vms.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/vendors")
public class VendorController {

    private final VendorService vendorService;

    public VendorController(VendorService vendorService) {
        this.vendorService = vendorService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Vendor>>> getAllVendors() {
        return ResponseEntity.ok(ApiResponse.success(vendorService.getAllVendors()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Vendor>> getVendorById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(vendorService.getVendorById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Vendor>> createVendor(@RequestBody Vendor vendor, Authentication auth) {
        String user = auth != null ? auth.getName() : "Anonymous";
        Vendor created = vendorService.createVendor(vendor, user);
        return ResponseEntity.ok(ApiResponse.success("Vendor registered successfully", created));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<Vendor>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        String status = body.get("status");
        String reason = body.get("reason");
        String user = auth != null ? auth.getName() : "Admin";
        Vendor updated = vendorService.updateStatus(id, status, reason, user);
        return ResponseEntity.ok(ApiResponse.success("Vendor status updated successfully", updated));
    }

    @PatchMapping("/{id}/tier")
    public ResponseEntity<ApiResponse<Vendor>> updateTier(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        VendorTier tier = VendorTier.valueOf(body.get("tier").toUpperCase());
        String user = auth != null ? auth.getName() : "Admin";
        Vendor updated = vendorService.updateTier(id, tier, user);
        return ResponseEntity.ok(ApiResponse.success("Vendor tier updated successfully", updated));
    }
}
