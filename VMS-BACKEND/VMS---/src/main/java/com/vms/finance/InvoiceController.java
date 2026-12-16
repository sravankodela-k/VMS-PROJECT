package com.vms.finance;

import com.vms.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Invoice>>> getAllInvoices() {
        return ResponseEntity.ok(ApiResponse.success(invoiceService.getAllInvoices()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Invoice>> getInvoiceById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(invoiceService.getInvoiceById(id)));
    }

    @GetMapping("/{id}/payments")
    public ResponseEntity<ApiResponse<List<Payment>>> getPayments(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(invoiceService.getPaymentsByInvoice(id)));
    }

    @PostMapping("/generate/{joiningId}")
    public ResponseEntity<ApiResponse<Invoice>> generateInvoice(
            @PathVariable Long joiningId,
            @RequestBody(required = false) Map<String, Double> body,
            Authentication auth) {
        Double feePercentage = body != null ? body.get("feePercentage") : null;
        String user = auth != null ? auth.getName() : "Finance";
        Invoice created = invoiceService.generateInvoiceFromJoining(joiningId, feePercentage, user);
        return ResponseEntity.ok(ApiResponse.success("Invoice generated successfully", created));
    }

    @PatchMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<Invoice>> approveInvoice(@PathVariable Long id, Authentication auth) {
        String user = auth != null ? auth.getName() : "Super Admin";
        Invoice approved = invoiceService.approveInvoice(id, user);
        return ResponseEntity.ok(ApiResponse.success("Invoice approved", approved));
    }

    @PostMapping("/{id}/payments")
    public ResponseEntity<ApiResponse<Payment>> recordPayment(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            Authentication auth) {
        Double amount = Double.valueOf(body.get("amount").toString());
        String method = (String) body.get("paymentMethod");
        String referenceNumber = (String) body.get("referenceNumber");
        String user = auth != null ? auth.getName() : "Client Admin";

        Payment payment = invoiceService.recordPayment(id, amount, method, referenceNumber, user);
        return ResponseEntity.ok(ApiResponse.success("Payment recorded successfully", payment));
    }
}
