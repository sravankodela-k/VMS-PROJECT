package com.example.potla_vms.vendor.service.impl;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.config.AppProperties;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.security.SecurityUtils;
import com.example.potla_vms.common.storage.FileStorageService;
import com.example.potla_vms.common.storage.FileValidator;
import com.example.potla_vms.vendor.dto.DocumentReviewRequest;
import com.example.potla_vms.vendor.dto.VendorDocumentResponse;
import com.example.potla_vms.vendor.entity.DocumentReviewStatus;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorDocument;
import com.example.potla_vms.vendor.entity.VendorDocumentType;
import com.example.potla_vms.vendor.entity.VendorStatus;
import com.example.potla_vms.vendor.mapper.VendorMapper;
import com.example.potla_vms.vendor.repository.VendorDocumentRepository;
import com.example.potla_vms.vendor.repository.VendorRepository;
import com.example.potla_vms.vendor.service.VendorAccess;
import com.example.potla_vms.vendor.service.VendorDocumentService;
import com.example.potla_vms.vendor.service.VendorNotifier;

@Service
public class VendorDocumentServiceImpl implements VendorDocumentService {

    private static final String ENTITY = "VENDOR";
    private static final int MAX_DOCUMENTS = 30;

    private final VendorRepository vendorRepository;
    private final VendorDocumentRepository documentRepository;
    private final FileStorageService storage;
    private final AuditLogService audit;
    private final VendorNotifier notifier;
    private final AppProperties props;

    public VendorDocumentServiceImpl(VendorRepository vendorRepository, VendorDocumentRepository documentRepository,
                                     FileStorageService storage, AuditLogService audit, VendorNotifier notifier,
                                     AppProperties props) {
        this.vendorRepository = vendorRepository;
        this.documentRepository = documentRepository;
        this.storage = storage;
        this.audit = audit;
        this.notifier = notifier;
        this.props = props;
    }

    @Override
    @Transactional(readOnly = true)
    public List<VendorDocumentResponse> list(VendorAccess access) {
        findVendor(access.vendorId());
        return documentRepository.findByVendor_IdOrderByUploadedAtDescIdDesc(access.vendorId()).stream()
                .map(VendorMapper::toDocument).toList();
    }

    @Override
    @Transactional
    public VendorDocumentResponse upload(VendorAccess access, MultipartFile file, String documentType) {
        Vendor vendor = findVendor(access.vendorId());
        access.assertCanModify(vendor);
        VendorDocumentType type = VendorRegistrationServiceImpl.parseType(documentType);
        if (documentRepository.countByVendor_Id(vendor.getId()) >= MAX_DOCUMENTS) {
            throw new BusinessRuleException("TOO_MANY_DOCUMENTS", "The document limit for this agency has been reached.");
        }
        FileValidator.ValidatedFile info = FileValidator.validate(file, props.storage().maxFileSizeMb() * 1024L * 1024L);

        String key = storage.store(file, "vendors/" + vendor.getId(), info.extension());
        try {
            VendorDocument doc = VendorRegistrationServiceImpl.newDocument(vendor, type, info, key, file, Instant.now(), access.userId());
            doc = documentRepository.save(doc);
            audit.record(ENTITY, vendor.getId(), "DOCUMENT_UPLOADED", null, type.name(), info.safeFileName());
            return VendorMapper.toDocument(doc);
        } catch (RuntimeException e) {
            storage.delete(key);
            throw e;
        }
    }

    @Override
    @Transactional
    public void delete(VendorAccess access, Long documentId) {
        Vendor vendor = findVendor(access.vendorId());
        access.assertCanModify(vendor);
        VendorDocument doc = findDocument(access.vendorId(), documentId);
        if (!access.staff()) {
            boolean editable = vendor.getStatus() == VendorStatus.PENDING || vendor.getStatus() == VendorStatus.REJECTED;
            if (!editable || doc.getReviewStatus() == DocumentReviewStatus.VERIFIED) {
                throw new BusinessRuleException("DOCUMENT_LOCKED",
                        "Verified documents, or documents of an approved agency, can only be removed by the VMS team.");
            }
        }
        String key = doc.getStorageKey();
        documentRepository.delete(doc);
        storage.delete(key);
        audit.record(ENTITY, vendor.getId(), "DOCUMENT_DELETED", doc.getDocumentType().name(), null, doc.getFileName());
    }

    @Override
    @Transactional
    public VendorDocumentResponse review(Long vendorId, Long documentId, DocumentReviewRequest request) {
        findVendor(vendorId);
        VendorDocument doc = findDocument(vendorId, documentId);
        if (request.status() == DocumentReviewStatus.PENDING) {
            throw new BusinessRuleException("INVALID_REVIEW_STATUS", "Choose VERIFIED or REJECTED.");
        }
        String remark = VendorMapper.clean(request.remark());
        if (request.status() == DocumentReviewStatus.REJECTED && remark == null) {
            throw new BusinessRuleException("REMARK_REQUIRED", "Explain why the document is rejected.");
        }
        DocumentReviewStatus previous = doc.getReviewStatus();
        doc.setReviewStatus(request.status());
        doc.setReviewRemark(remark);
        doc.setReviewedAt(Instant.now());
        doc.setReviewedBy(SecurityUtils.currentUser().map(u -> u.userId()).orElse(null));
        documentRepository.save(doc);
        audit.record(ENTITY, vendorId, "DOCUMENT_" + request.status().name(), previous.name(), doc.getDocumentType().name(), remark);

        if (request.status() == DocumentReviewStatus.REJECTED) {
            notifier.inApp(vendorId, "DOCUMENT_REJECTED", "A document was rejected",
                    doc.getDocumentType().name().replace('_', ' ').toLowerCase() + ": " + remark, "/agency");
        }
        return VendorMapper.toDocument(doc);
    }

    @Override
    @Transactional
    public Download download(VendorAccess access, Long documentId) {
        findVendor(access.vendorId());
        VendorDocument doc = findDocument(access.vendorId(), documentId);
        if (access.staff()) {
            audit.record(ENTITY, access.vendorId(), "DOCUMENT_DOWNLOADED", null, doc.getDocumentType().name(), doc.getFileName());
        }
        return new Download(storage.load(doc.getStorageKey()), doc.getFileName(), doc.getContentType(), doc.getSizeBytes());
    }

    private Vendor findVendor(Long id) {
        return vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VENDOR_NOT_FOUND", "Vendor not found."));
    }

    private VendorDocument findDocument(Long vendorId, Long documentId) {
        return documentRepository.findByIdAndVendor_Id(documentId, vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("DOCUMENT_NOT_FOUND", "Document not found."));
    }
}
