package com.example.potla_vms.common.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/** Secure storage for uploaded files. Files are never served by path; only through authorized API calls. */
public interface FileStorageService {

    /** Stores the (already validated) file under a generated name and returns its storage key. */
    String store(MultipartFile file, String folder, String extension);

    Resource load(String storageKey);

    void delete(String storageKey);
}
