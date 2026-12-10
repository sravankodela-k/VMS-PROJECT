package com.example.potla_vms.vendor.service;

import java.util.List;

import com.example.potla_vms.vendor.dto.AgreementRequest;
import com.example.potla_vms.vendor.dto.AgreementResponse;

public interface VendorAgreementService {

    List<AgreementResponse> list(VendorAccess access);

    AgreementResponse create(Long vendorId, AgreementRequest request);

    AgreementResponse update(Long vendorId, Long agreementId, AgreementRequest request);

    AgreementResponse terminate(Long vendorId, Long agreementId, String reason);
}
