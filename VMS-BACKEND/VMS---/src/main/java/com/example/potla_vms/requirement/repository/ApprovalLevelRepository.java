package com.example.potla_vms.requirement.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.potla_vms.requirement.entity.ApprovalLevel;

public interface ApprovalLevelRepository extends JpaRepository<ApprovalLevel, Long> {

    List<ApprovalLevel> findByClientIdIsNullAndActiveTrueOrderByLevelOrderAsc();

    List<ApprovalLevel> findByClientIdAndActiveTrueOrderByLevelOrderAsc(Long clientId);

    List<ApprovalLevel> findByClientIdIsNullOrderByLevelOrderAsc();

    List<ApprovalLevel> findByClientIdOrderByLevelOrderAsc(Long clientId);

    void deleteByClientIdIsNull();

    void deleteByClientId(Long clientId);
}
