package com.example.potla_vms.allocation.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.potla_vms.allocation.entity.AllocationHistory;

public interface AllocationHistoryRepository extends JpaRepository<AllocationHistory, Long> {

    List<AllocationHistory> findByAllocation_IdOrderByCreatedAtDescIdDesc(Long allocationId);
}
