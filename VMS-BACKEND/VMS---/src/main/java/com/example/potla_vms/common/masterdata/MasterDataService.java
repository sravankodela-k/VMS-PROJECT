package com.example.potla_vms.common.masterdata;

import java.util.List;
import java.util.Map;

public interface MasterDataService {

    List<MasterDataResponse> list(String category, boolean includeInactive);

    Map<String, List<MasterDataResponse>> groupedActive();

    MasterDataResponse create(MasterDataRequest request);

    MasterDataResponse update(Long id, MasterDataRequest request);

    void delete(Long id);
}
