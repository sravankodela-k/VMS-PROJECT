package com.example.potla_vms.common.masterdata;

public record MasterDataResponse(Long id, String category, String code, String label, String description,
                                 int sortOrder, boolean active) {

    public static MasterDataResponse from(MasterData m) {
        return new MasterDataResponse(m.getId(), m.getCategory(), m.getCode(), m.getLabel(),
                m.getDescription(), m.getSortOrder(), m.isActive());
    }
}
