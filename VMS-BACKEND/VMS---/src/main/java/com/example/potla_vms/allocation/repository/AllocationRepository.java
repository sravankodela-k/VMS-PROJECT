package com.example.potla_vms.allocation.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.potla_vms.allocation.entity.Allocation;
import com.example.potla_vms.allocation.entity.AllocationStatus;
import com.example.potla_vms.vendor.entity.VendorStatus;

public interface AllocationRepository extends JpaRepository<Allocation, Long>, JpaSpecificationExecutor<Allocation> {

    List<Allocation> findByRequirement_IdOrderByAllocatedAtDescIdDesc(Long requirementId);

    List<Allocation> findByVendor_IdOrderByAllocatedAtDescIdDesc(Long vendorId);

    List<Allocation> findByVendor_IdAndStatusOrderByAllocatedAtDescIdDesc(Long vendorId, AllocationStatus status);

    List<Allocation> findByRequirement_Id(Long requirementId);

    boolean existsByRequirement_IdAndVendor_IdAndStatusIn(Long requirementId, Long vendorId,
                                                          Collection<AllocationStatus> statuses);

    Optional<Allocation> findFirstByRequirement_IdAndVendor_IdAndStatusOrderByIdDesc(Long requirementId, Long vendorId,
                                                                                    AllocationStatus status);

    long countByRequirement_IdAndStatusIn(Long requirementId, Collection<AllocationStatus> statuses);

    boolean existsByReallocatedFromId(Long reallocatedFromId);

    List<Allocation> findByReallocatedFromIdIn(Collection<Long> reallocatedFromIds);

    Optional<Allocation> findFirstByReallocatedFromIdOrderByIdDesc(Long reallocatedFromId);

    /** Does this vendor agency (approved) hold a live allocation of the requirement? Drives vendor requirement access. */
    @Query("select count(a) > 0 from Allocation a where a.requirement.id = :requirementId and a.vendor.id = :vendorId "
            + "and a.status in :statuses and a.vendor.status = :vendorStatus")
    boolean existsVisibleToVendor(@Param("requirementId") Long requirementId, @Param("vendorId") Long vendorId,
                                  @Param("statuses") Collection<AllocationStatus> statuses,
                                  @Param("vendorStatus") VendorStatus vendorStatus);

    @Query("select distinct a.requirement.id from Allocation a where a.vendor.id = :vendorId "
            + "and a.status in :statuses and a.vendor.status = :vendorStatus")
    List<Long> findVisibleRequirementIds(@Param("vendorId") Long vendorId,
                                         @Param("statuses") Collection<AllocationStatus> statuses,
                                         @Param("vendorStatus") VendorStatus vendorStatus);

    // ---- scheduler

    @Query("select a.id from Allocation a where a.status = :status and a.responseDeadline < :now order by a.responseDeadline")
    List<Long> findIdsAwaitingResponseBefore(@Param("status") AllocationStatus status, @Param("now") Instant now,
                                             Pageable pageable);

    @Query("select a.id from Allocation a where a.status = :status and a.slaDueAt < :now "
            + "and a.slaBreachedAt is null and a.submissionsCount = 0 order by a.slaDueAt")
    List<Long> findIdsWithSlaBreach(@Param("status") AllocationStatus status, @Param("now") Instant now,
                                    Pageable pageable);

    // ---- submission counter (atomic, so two concurrent submissions cannot exceed the cap)

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Allocation a set a.submissionsCount = a.submissionsCount + 1 where a.id = :id "
            + "and a.status = :status and a.submissionsCount < a.submissionCap and a.submissionDeadline >= :today")
    int incrementSubmissions(@Param("id") Long id, @Param("status") AllocationStatus status,
                             @Param("today") LocalDate today);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Allocation a set a.submissionsCount = a.submissionsCount - 1 where a.id = :id and a.submissionsCount > 0")
    int decrementSubmissions(@Param("id") Long id);

    // ---- statistics and vendor performance

    @Query("select a.status, count(a) from Allocation a group by a.status")
    List<Object[]> countByStatusAll();

    @Query("select a.status, count(a) from Allocation a where a.vendor.id = :vendorId group by a.status")
    List<Object[]> countByStatusForVendor(@Param("vendorId") Long vendorId);

    @Query("select a.status, count(a) from Allocation a where a.requirement.client.id = :clientId group by a.status")
    List<Object[]> countByStatusForClient(@Param("clientId") Long clientId);

    @Query("select a.vendor.id, a.status, count(a) from Allocation a where a.vendor.id in :vendorIds "
            + "group by a.vendor.id, a.status")
    List<Object[]> countByVendorAndStatus(@Param("vendorIds") Collection<Long> vendorIds);

    @Query("select a.vendor.id, count(a) from Allocation a where a.vendor.id in :vendorIds "
            + "and a.slaBreachedAt is not null group by a.vendor.id")
    List<Object[]> countSlaBreachesByVendor(@Param("vendorIds") Collection<Long> vendorIds);

    @Query("select a.vendor.id, count(a) from Allocation a where a.vendor.id in :vendorIds "
            + "and a.status in :statuses group by a.vendor.id")
    List<Object[]> countByVendorAndStatusIn(@Param("vendorIds") Collection<Long> vendorIds,
                                            @Param("statuses") Collection<AllocationStatus> statuses);

}
