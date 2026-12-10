package com.example.potla_vms.common.masterdata;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;

@Service
public class MasterDataServiceImpl implements MasterDataService {

    private final MasterDataRepository repository;

    public MasterDataServiceImpl(MasterDataRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MasterDataResponse> list(String category, boolean includeInactive) {
        List<MasterData> items;
        if (category == null || category.isBlank()) {
            items = includeInactive
                    ? repository.findAllByOrderByCategoryAscSortOrderAscLabelAsc()
                    : repository.findByActiveTrueOrderByCategoryAscSortOrderAscLabelAsc();
        } else {
            String cat = normUpper(category);
            items = includeInactive
                    ? repository.findByCategoryOrderBySortOrderAscLabelAsc(cat)
                    : repository.findByCategoryAndActiveTrueOrderBySortOrderAscLabelAsc(cat);
        }
        return items.stream().map(MasterDataResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, List<MasterDataResponse>> groupedActive() {
        Map<String, List<MasterDataResponse>> grouped = new LinkedHashMap<>();
        for (MasterData m : repository.findByActiveTrueOrderByCategoryAscSortOrderAscLabelAsc()) {
            grouped.computeIfAbsent(m.getCategory(), k -> new ArrayList<>()).add(MasterDataResponse.from(m));
        }
        return grouped;
    }

    @Override
    @Transactional
    public MasterDataResponse create(MasterDataRequest request) {
        String category = normUpper(request.category());
        String code = normUpper(request.code());
        if (repository.existsByCategoryIgnoreCaseAndCodeIgnoreCase(category, code)) {
            throw new DuplicateResourceException("MASTER_DATA_EXISTS",
                    "Master value " + code + " already exists in " + category + ".");
        }
        MasterData entity = new MasterData();
        apply(entity, category, code, request);
        return MasterDataResponse.from(repository.save(entity));
    }

    @Override
    @Transactional
    public MasterDataResponse update(Long id, MasterDataRequest request) {
        MasterData entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("MASTER_DATA_NOT_FOUND", "Master data entry not found."));
        String category = normUpper(request.category());
        String code = normUpper(request.code());
        if (repository.existsByCategoryIgnoreCaseAndCodeIgnoreCaseAndIdNot(category, code, id)) {
            throw new DuplicateResourceException("MASTER_DATA_EXISTS",
                    "Master value " + code + " already exists in " + category + ".");
        }
        apply(entity, category, code, request);
        return MasterDataResponse.from(repository.save(entity));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        MasterData entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("MASTER_DATA_NOT_FOUND", "Master data entry not found."));
        repository.delete(entity);
    }

    private static void apply(MasterData entity, String category, String code, MasterDataRequest request) {
        entity.setCategory(category);
        entity.setCode(code);
        entity.setLabel(request.label().trim());
        entity.setDescription(request.description() == null || request.description().isBlank()
                ? null : request.description().trim());
        entity.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        entity.setActive(request.active() == null || request.active());
    }

    private static String normUpper(String v) {
        return v.trim().toUpperCase(Locale.ROOT);
    }
}
