package com.example.potla_vms.client.service;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.client.dto.ClientDocumentResponse;
import com.example.potla_vms.client.dto.DocumentReviewRequest;

public interface ClientDocumentService {

    record Download(Resource resource, String fileName, String contentType, long size) {
    }

    List<ClientDocumentResponse> list(ClientAccess access);

    ClientDocumentResponse upload(ClientAccess access, MultipartFile file, String documentType);

    void delete(ClientAccess access, Long documentId);

    /** Staff (CLIENT_REVIEW): mark a document verified or rejected with a remark. */
    ClientDocumentResponse review(Long clientId, Long documentId, DocumentReviewRequest request);

    Download download(ClientAccess access, Long documentId);
}
