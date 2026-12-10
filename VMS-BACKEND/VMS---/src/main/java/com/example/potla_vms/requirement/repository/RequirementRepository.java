package com.example.potla_vms.requirement.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import com.example.potla_vms.requirement.entity.Requirement;
import com.example.potla_vms.requirement.entity.RequirementStatus;

public interface RequirementRepository extends JpaRepository<Requirement, Long>, JpaSpecificationExecutor<Requirement> {

    Optional<Requirement> findByRequirementCode(String requirementCode);

    long countByStatus(RequirementStatus status);

    long countByClient_IdAndStatus(Long clientId, RequirementStatus status);

    @Query("SELECT COALESCE(MAX(r.id), 0) FROM Requirement r")
    long findMaxId();
}
