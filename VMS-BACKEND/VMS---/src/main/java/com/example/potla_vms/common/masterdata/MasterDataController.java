package com.example.potla_vms.common.masterdata;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.common.response.ApiResponse;

import jakarta.validation.Valid;

/** Configurable master data (skills, locations, work modes, employment types, education, notice periods, currencies). */
@RestController
@RequestMapping("/api/master-data")
public class MasterDataController {

    private final MasterDataService masterDataService;

    public MasterDataController(MasterDataService masterDataService) {
        this.masterDataService = masterDataService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<MasterDataResponse>>> list(
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        return ResponseEntity.ok(ApiResponse.ok("Master data loaded", masterDataService.list(category, includeInactive)));
    }

    @GetMapping("/grouped")
    public ResponseEntity<ApiResponse<Map<String, List<MasterDataResponse>>>> grouped() {
        return ResponseEntity.ok(ApiResponse.ok("Master data loaded", masterDataService.groupedActive()));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('MASTER_DATA_MANAGE')")
    public ResponseEntity<ApiResponse<MasterDataResponse>> create(@Valid @RequestBody MasterDataRequest request) {
        return ResponseEntity.status(201).body(ApiResponse.ok("Master data created", masterDataService.create(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('MASTER_DATA_MANAGE')")
    public ResponseEntity<ApiResponse<MasterDataResponse>> update(@PathVariable Long id,
                                                                  @Valid @RequestBody MasterDataRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Master data updated", masterDataService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('MASTER_DATA_MANAGE')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        masterDataService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Master data deleted"));
    }
}
