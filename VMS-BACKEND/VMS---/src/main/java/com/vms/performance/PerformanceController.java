package com.vms.performance;

import com.vms.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/performance")
public class PerformanceController {

    private final PerformanceService performanceService;

    public PerformanceController(PerformanceService performanceService) {
        this.performanceService = performanceService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<VendorPerformance>>> getAllPerformance(@RequestParam(required = false) Long vendorId) {
        if (vendorId != null) {
            return ResponseEntity.ok(ApiResponse.success(performanceService.getPerformanceByVendor(vendorId)));
        }
        return ResponseEntity.ok(ApiResponse.success(performanceService.getAllPerformanceRecords()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<VendorPerformance>> savePerformance(@RequestBody VendorPerformance performance, Authentication auth) {
        String user = auth != null ? auth.getName() : "Super Admin";
        VendorPerformance saved = performanceService.savePerformance(performance, user);
        return ResponseEntity.ok(ApiResponse.success("Performance scorecard updated", saved));
    }
}
