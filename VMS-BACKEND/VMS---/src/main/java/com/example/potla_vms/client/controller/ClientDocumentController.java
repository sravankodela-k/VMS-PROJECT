package com.example.potla_vms.client.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.client.dto.ClientDocumentResponse;
import com.example.potla_vms.client.dto.DocumentReviewRequest;
import com.example.potla_vms.client.service.ClientAccessService;
import com.example.potla_vms.client.service.ClientDocumentService;
import com.example.potla_vms.common.response.ApiResponse;

import jakarta.validation.Valid;

/** KYC / verification documents. Files are only reachable through these authorized endpoints. */
@RestController
@RequestMapping("/api/clients/{ref}/documents")
public class ClientDocumentController {

    private final ClientAccessService access;
    private final ClientDocumentService documentService;

    public ClientDocumentController(ClientAccessService access, ClientDocumentService documentService) {
        this.access = access;
        this.documentService = documentService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ClientDocumentResponse>>> list(@PathVariable String ref) {
        return ResponseEntity.ok(ApiResponse.ok("Documents loaded", documentService.list(access.forRead(ref))));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ClientDocumentResponse>> upload(@PathVariable String ref,
                                                                      @RequestPart("file") MultipartFile file,
                                                                      @RequestParam("documentType") String documentType) {
        return ResponseEntity.status(201).body(ApiResponse.ok("Document uploaded",
                documentService.upload(access.forWrite(ref), file, documentType)));
    }

    @DeleteMapping("/{documentId}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String ref, @PathVariable Long documentId) {
        documentService.delete(access.forWrite(ref), documentId);
        return ResponseEntity.ok(ApiResponse.ok("Document deleted"));
    }

    @GetMapping("/{documentId}/download")
    public ResponseEntity<Resource> download(@PathVariable String ref, @PathVariable Long documentId) {
        ClientDocumentService.Download file = documentService.download(access.forRead(ref), documentId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.size())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.fileName(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(file.resource());
    }

    @PatchMapping("/{documentId}/review")
    @PreAuthorize("hasAuthority('CLIENT_REVIEW')")
    public ResponseEntity<ApiResponse<ClientDocumentResponse>> review(@PathVariable String ref,
                                                                      @PathVariable Long documentId,
                                                                      @Valid @RequestBody DocumentReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Document reviewed",
                documentService.review(access.requireNumericId(ref), documentId, request)));
    }
}
