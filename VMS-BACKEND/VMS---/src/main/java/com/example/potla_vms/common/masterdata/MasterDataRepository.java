package com.example.potla_vms.common.masterdata;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MasterDataRepository extends JpaRepository<MasterData, Long> {

    List<MasterData> findByCategoryAndActiveTrueOrderBySortOrderAscLabelAsc(String category);

    List<MasterData> findByCategoryOrderBySortOrderAscLabelAsc(String category);

    List<MasterData> findByActiveTrueOrderByCategoryAscSortOrderAscLabelAsc();

    List<MasterData> findAllByOrderByCategoryAscSortOrderAscLabelAsc();

    boolean existsByCategoryIgnoreCaseAndCodeIgnoreCase(String category, String code);

    boolean existsByCategoryIgnoreCaseAndCodeIgnoreCaseAndIdNot(String category, String code, Long id);
}
