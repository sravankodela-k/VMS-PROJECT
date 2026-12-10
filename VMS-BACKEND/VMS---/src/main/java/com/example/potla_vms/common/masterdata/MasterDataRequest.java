package com.example.potla_vms.common.masterdata;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MasterDataRequest(
        @NotBlank(message = "Category is required") @Size(max = 50) String category,
        @NotBlank(message = "Code is required") @Size(max = 80) String code,
        @NotBlank(message = "Label is required") @Size(max = 150) String label,
        @Size(max = 255) String description,
        Integer sortOrder,
        Boolean active) {
}
