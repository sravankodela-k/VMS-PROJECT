package com.example.potla_vms.client.service.impl;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.client.dto.ClientDocumentResponse;
import com.example.potla_vms.client.dto.DocumentReviewRequest;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientDocument;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.client.entity.DocumentType;
import com.example.potla_vms.client.entity.ReviewStatus;
import com.example.potla_vms.client.mapper.ClientMapper;
import com.example.potla_vms.client.repository.ClientDocumentRepository;
import com.example.potla_vms.client.repository.ClientRepository;
import com.example.potla_vms.client.service.ClientAccess;
import com.example.potla_vms.client.service.ClientDocumentService;
import com.example.potla_vms.client.service.ClientNotifier;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.config.AppProperties;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.security.SecurityUtils;
import com.example.potla_vms.common.storage.FileStorageService;
import com.example.potla_vms.common.storage.FileValidator;

@Service
public class ClientDocumentServiceImpl implements ClientDocumentService {

    private static final String ENTITY = "CLIENT";
    private static final int MAX_DOCUMENTS = 30;

    private final ClientRepository clientRepository;
    private final ClientDocumentRepository documentRepository;
    private final FileStorageService storage;
    private final AuditLogService audit;
    private final ClientNotifier notifier;
    private final AppProperties props;

    public ClientDocumentServiceImpl(ClientRepository clientRepository, ClientDocumentRepository documentRepository,
                                     FileStorageService storage, AuditLogService audit, ClientNotifier notifier,
                                     AppProperties props) {
        this.clientRepository = clientRepository;
        this.documentRepository = documentRepository;
        this.storage = storage;
        this.audit = audit;
        this.notifier = notifier;
        this.props = props;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientDocumentResponse> list(ClientAccess access) {
        findClient(access.clientId());
        return documentRepository.findByClient_IdOrderByUploadedAtDescIdDesc(access.clientId()).stream()
                .map(ClientMapper::toDocument).toList();
    }

    @Override
    @Transactional
    public ClientDocumentResponse upload(ClientAccess access, MultipartFile file, String documentType) {
        Client client = findClient(access.clientId());
        access.assertCanModify(client);
        DocumentType type = ClientRegistrationServiceImpl.parseType(documentType);
        if (documentRepository.countByClient_Id(client.getId()) >= MAX_DOCUMENTS) {
            throw new BusinessRuleException("TOO_MANY_DOCUMENTS", "The document limit for this company has been reached.");
        }
        long maxBytes = props.storage().maxFileSizeMb() * 1024L * 1024L;
        FileValidator.ValidatedFile info = FileValidator.validate(file, maxBytes);

        String key = storage.store(file, "clients/" + client.getId(), info.extension());
        try {
            ClientDocument doc = ClientRegistrationServiceImpl.newDocument(client, type, info, key, file,
                    Instant.now(), access.userId());
            doc = documentRepository.save(doc);
            audit.record(ENTITY, client.getId(), "DOCUMENT_UPLOADED", null, type.name(), info.safeFileName());
            return ClientMapper.toDocument(doc);
        } catch (RuntimeException e) {
            storage.delete(key);
            throw e;
        }
    }

    @Override
    @Transactional
    public void delete(ClientAccess access, Long documentId) {
        Client client = findClient(access.clientId());
        access.assertCanModify(client);
        ClientDocument doc = findDocument(access.clientId(), documentId);
        if (!access.staff()) {
            boolean editableStatus = client.getStatus() == ClientStatus.PENDING || client.getStatus() == ClientStatus.REJECTED;
            if (!editableStatus || doc.getReviewStatus() == ReviewStatus.VERIFIED) {
                throw new BusinessRuleException("DOCUMENT_LOCKED",
                        "Verified documents, or documents of an approved company, can only be removed by the VMS team.");
            }
        }
        String key = doc.getStorageKey();
        documentRepository.delete(doc);
        storage.delete(key);
        audit.record(ENTITY, client.getId(), "DOCUMENT_DELETED", doc.getDocumentType().name(), null, doc.getFileName());
    }

    @Override
    @Transactional
    public ClientDocumentResponse review(Long clientId, Long documentId, DocumentReviewRequest request) {
        Client client = findClient(clientId);
        ClientDocument doc = findDocument(clientId, documentId);
        if (request.status() == ReviewStatus.PENDING) {
            throw new BusinessRuleException("INVALID_REVIEW_STATUS", "Choose VERIFIED or REJECTED.");
        }
        String remark = ClientMapper.clean(request.remark());
        if (request.status() == ReviewStatus.REJECTED && remark == null) {
            throw new BusinessRuleException("REMARK_REQUIRED", "Explain why the document is rejected.");
        }
        ReviewStatus previous = doc.getReviewStatus();
        doc.setReviewStatus(request.status());
        doc.setReviewRemark(remark);
        doc.setReviewedAt(Instant.now());
        doc.setReviewedBy(SecurityUtils.currentUser().map(u -> u.userId()).orElse(null));
        documentRepository.save(doc);
        audit.record(ENTITY, clientId, "DOCUMENT_" + request.status().name(), previous.name(), doc.getDocumentType().name(), remark);

        if (request.status() == ReviewStatus.REJECTED) {
            notifier.inApp(clientId, "DOCUMENT_REJECTED", "A document was rejected",
                    doc.getDocumentType().name().replace('_', ' ').toLowerCase() + ": " + remark, "/company");
        }
        return ClientMapper.toDocument(doc);
    }

    @Override
    @Transactional
    public Download download(ClientAccess access, Long documentId) {
        findClient(access.clientId());
        ClientDocument doc = findDocument(access.clientId(), documentId);
        if (access.staff()) {
            // "Maintain audit logs for important data access": staff downloads of KYC documents are recorded.
            audit.record(ENTITY, access.clientId(), "DOCUMENT_DOWNLOADED", null, doc.getDocumentType().name(), doc.getFileName());
        }
        return new Download(storage.load(doc.getStorageKey()), doc.getFileName(), doc.getContentType(), doc.getSizeBytes());
    }

    private Client findClient(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CLIENT_NOT_FOUND", "Client not found."));
    }

    private ClientDocument findDocument(Long clientId, Long documentId) {
        return documentRepository.findByIdAndClient_Id(documentId, clientId)
                .orElseThrow(() -> new ResourceNotFoundException("DOCUMENT_NOT_FOUND", "Document not found."));
    }
}
