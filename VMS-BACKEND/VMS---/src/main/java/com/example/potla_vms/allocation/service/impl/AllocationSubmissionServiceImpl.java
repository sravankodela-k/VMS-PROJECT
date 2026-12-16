package com.example.potla_vms.allocation.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.allocation.dto.SubmissionEligibilityResponse;
import com.example.potla_vms.allocation.entity.Allocation;
import com.example.potla_vms.allocation.entity.AllocationStatus;
import com.example.potla_vms.allocation.repository.AllocationRepository;
import com.example.potla_vms.allocation.service.AllocationSubmissionService;
import com.example.potla_vms.allocation.service.SubmissionRules;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.repository.VendorUserRepository;

@Service
public class AllocationSubmissionServiceImpl implements AllocationSubmissionService {

    private final AllocationRepository allocationRepository;
    private final VendorUserRepository vendorUserRepository;

    public AllocationSubmissionServiceImpl(AllocationRepository allocationRepository,
                                           VendorUserRepository vendorUserRepository) {
        this.allocationRepository = allocationRepository;
        this.vendorUserRepository = vendorUserRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public SubmissionEligibilityResponse checkEligibility(Long requirementId, Long vendorUserId) {
        Allocation a = resolve(requirementId, vendorUserId);
        return SubmissionRules.evaluate(a, LocalDate.now());
    }

    @Override
    @Transactional(readOnly = true)
    public SubmissionEligibilityResponse assertCanSubmit(Long requirementId, Long vendorUserId) {
        SubmissionEligibilityResponse result = checkEligibility(requirementId, vendorUserId);
        if (!result.eligible()) {
            throw new BusinessRuleException(result.reasonCode(), result.message());
        }
        return result;
    }

    @Override
    @Transactional
    public SubmissionEligibilityResponse registerSubmission(Long requirementId, Long vendorUserId) {
        Allocation allocation = resolve(requirementId, vendorUserId);
        LocalDate today = LocalDate.now();
        SubmissionEligibilityResponse check = SubmissionRules.evaluate(allocation, today);
        if (!check.eligible()) {
            throw new BusinessRuleException(check.reasonCode(), check.message());
        }
        // The guarded UPDATE is the real gate: it only succeeds while the allocation is accepted, before the
        // deadline and under the cap, so concurrent submissions cannot overshoot.
        int updated = allocationRepository.incrementSubmissions(allocation.getId(), AllocationStatus.ACCEPTED, today);
        if (updated == 0) {
            Allocation fresh = allocationRepository.findById(allocation.getId()).orElse(allocation);
            SubmissionEligibilityResponse again = SubmissionRules.evaluate(fresh, today);
            throw new BusinessRuleException(again.eligible() ? "SUBMISSION_CAP_REACHED" : again.reasonCode(),
                    again.eligible() ? "The submission cap has been reached." : again.message());
        }
        Allocation after = allocationRepository.findById(allocation.getId()).orElse(allocation);
        Instant now = Instant.now();
        if (after.getSubmissionsCount() == 1 && after.getSlaDueAt() != null && after.getSlaBreachedAt() == null
                && now.isAfter(after.getSlaDueAt())) {
            after.setSlaBreachedAt(now); // the first submission arrived after the SLA elapsed
            allocationRepository.save(after);
        }
        return SubmissionRules.result(after, true, null, null);
    }

    @Override
    @Transactional
    public void releaseSubmission(Long allocationId) {
        allocationRepository.decrementSubmissions(allocationId);
    }

    /** The caller's accepted allocation of the requirement; a pending one is reported as such, none as forbidden. */
    private Allocation resolve(Long requirementId, Long vendorUserId) {
        Vendor vendor = vendorUserRepository.findByUser_Id(vendorUserId)
                .orElseThrow(() -> new ForbiddenOperationException("NOT_A_VENDOR_USER",
                        "Only vendor agency users can submit candidates."))
                .getVendor();
        Optional<Allocation> accepted = allocationRepository
                .findFirstByRequirement_IdAndVendor_IdAndStatusOrderByIdDesc(requirementId, vendor.getId(),
                        AllocationStatus.ACCEPTED);
        if (accepted.isPresent()) {
            return accepted.get();
        }
        Optional<Allocation> pending = allocationRepository
                .findFirstByRequirement_IdAndVendor_IdAndStatusOrderByIdDesc(requirementId, vendor.getId(),
                        AllocationStatus.PENDING);
        if (pending.isPresent()) {
            return pending.get();
        }
        throw new ForbiddenOperationException("ALLOCATION_NOT_FOUND",
                "This requirement is not allocated to your agency.");
    }
}
