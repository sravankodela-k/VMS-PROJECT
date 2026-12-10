package com.example.potla_vms.vendor.service;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.vendor.dto.DocumentReviewRequest;
import com.example.potla_vms.vendor.dto.VendorDocumentResponse;

public interface VendorDocumentService {

    record Download(Resource resource, String fileName, String contentType, long size) {
    }

    List<VendorDocumentResponse> list(VendorAccess access);

    VendorDocumentResponse upload(VendorAccess access, MultipartFile file, String documentType);

    void delete(VendorAccess access, Long documentId);

    VendorDocumentResponse review(Long vendorId, Long documentId, DocumentReviewRequest request);

    Download download(VendorAccess access, Long documentId);
}
