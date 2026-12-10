package com.example.potla_vms.common.document;

import java.time.Instant;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface DocumentService {

    record Download(Resource resource, String fileName, String contentType, long size) {
    }

    List<DocumentResponse> list(String entityType, Long entityId);

    DocumentResponse upload(String entityType, Long entityId, String documentType, MultipartFile file,
                            String description, Long userId, String userEmail);

    Download download(String entityType, Long entityId, Long documentId);

    void delete(String entityType, Long entityId, Long documentId);
}
