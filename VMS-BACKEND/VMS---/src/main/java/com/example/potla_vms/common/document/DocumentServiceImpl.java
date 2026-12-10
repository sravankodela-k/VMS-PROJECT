package com.example.potla_vms.common.document;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.common.config.AppProperties;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.storage.FileStorageService;
import com.example.potla_vms.common.storage.FileValidator;
import com.example.potla_vms.common.util.TokenUtil;

@Service
public class DocumentServiceImpl implements DocumentService {

    private static final int MAX_DOCUMENTS_PER_ENTITY = 20;

    private final DocumentRepository repository;
    private final FileStorageService storage;
    private final AppProperties props;

    public DocumentServiceImpl(DocumentRepository repository, FileStorageService storage, AppProperties props) {
        this.repository = repository;
        this.storage = storage;
        this.props = props;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponse> list(String entityType, Long entityId) {
        return repository.findByEntityTypeAndEntityIdOrderByUploadedAtDescIdDesc(normalize(entityType), entityId)
                .stream().map(DocumentResponse::from).toList();
    }

    @Override
    @Transactional
    public DocumentResponse upload(String entityType, Long entityId, String documentType, MultipartFile file,
                                   String description, Long userId, String userEmail) {
        String normEntity = normalize(entityType);
        if (repository.countByEntityTypeAndEntityId(normEntity, entityId) >= MAX_DOCUMENTS_PER_ENTITY) {
            throw new BusinessRuleException("TOO_MANY_DOCUMENTS", "Maximum attachments limit reached for this record.");
        }
        long maxBytes = props.storage().maxFileSizeMb() * 1024L * 1024L;
        FileValidator.ValidatedFile info = FileValidator.validate(file, maxBytes);
        String folder = normEntity.toLowerCase(Locale.ROOT) + "s/" + entityId;
        String key = storage.store(file, folder, info.extension());
        try {
            Document doc = new Document();
            doc.setEntityType(normEntity);
            doc.setEntityId(entityId);
            doc.setDocumentType(documentType == null || documentType.isBlank()
                    ? "REQUIREMENT_ATTACHMENT"
                    : documentType.trim().toUpperCase(Locale.ROOT));
            doc.setFileName(info.safeFileName());
            doc.setStorageKey(key);
            doc.setContentType(info.contentType());
            doc.setSizeBytes(file.getSize());
            try {
                doc.setChecksum(TokenUtil.sha256(file.getBytes()));
            } catch (IOException e) {
                throw new BusinessRuleException("FILE_UNREADABLE", "The file could not be read.");
            }
            doc.setDescription(description == null || description.isBlank() ? null : description.trim());
            doc.setUploadedAt(Instant.now());
            doc.setUploadedBy(userId);
            doc.setUploadedByEmail(userEmail);
            return DocumentResponse.from(repository.save(doc));
        } catch (RuntimeException e) {
            storage.delete(key);
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Download download(String entityType, Long entityId, Long documentId) {
        Document doc = find(entityType, entityId, documentId);
        return new Download(storage.load(doc.getStorageKey()), doc.getFileName(), doc.getContentType(), doc.getSizeBytes());
    }

    @Override
    @Transactional
    public void delete(String entityType, Long entityId, Long documentId) {
        Document doc = find(entityType, entityId, documentId);
        String key = doc.getStorageKey();
        repository.delete(doc);
        storage.delete(key);
    }

    private Document find(String entityType, Long entityId, Long documentId) {
        return repository.findByIdAndEntityTypeAndEntityId(documentId, normalize(entityType), entityId)
                .orElseThrow(() -> new ResourceNotFoundException("DOCUMENT_NOT_FOUND", "Attachment not found."));
    }

    private static String normalize(String entityType) {
        return entityType.trim().toUpperCase(Locale.ROOT);
    }
}
