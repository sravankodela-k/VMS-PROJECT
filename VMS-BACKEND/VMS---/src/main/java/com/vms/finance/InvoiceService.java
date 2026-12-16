package com.vms.finance;

import com.vms.audit.AuditLogService;
import com.vms.joining.Joining;
import com.vms.joining.JoiningRepository;
import com.vms.joining.JoiningStatus;
import com.vms.notification.NotificationService;
import com.vms.offer.Offer;
import com.vms.offer.OfferRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final JoiningRepository joiningRepository;
    private final OfferRepository offerRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public InvoiceService(InvoiceRepository invoiceRepository,
                          PaymentRepository paymentRepository,
                          JoiningRepository joiningRepository,
                          OfferRepository offerRepository,
                          AuditLogService auditLogService,
                          NotificationService notificationService) {
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.joiningRepository = joiningRepository;
        this.offerRepository = offerRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    public List<Invoice> getAllInvoices() {
        return invoiceRepository.findAll();
    }

    public Invoice getInvoiceById(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found: " + id));
    }

    public List<Payment> getPaymentsByInvoice(Long invoiceId) {
        return paymentRepository.findByInvoiceId(invoiceId);
    }

    public Invoice generateInvoiceFromJoining(Long joiningId, Double feePercentage, String performedBy) {
        Joining joining = joiningRepository.findById(joiningId)
                .orElseThrow(() -> new IllegalArgumentException("Joining record not found: " + joiningId));

        if (joining.getStatus() != JoiningStatus.JOINED) {
            throw new IllegalArgumentException("Cannot generate invoice for unconfirmed joining (Rule 16)");
        }

        Offer offer = offerRepository.findById(joining.getOfferId())
                .orElseThrow(() -> new IllegalArgumentException("Offer not found"));

        double pct = feePercentage != null ? feePercentage : 8.33; // Standard 8.33% (~1 month CTC)
        double ctc = offer.getCtc();
        double baseAmount = Math.round((ctc * (pct / 100.0)) * 100.0) / 100.0;
        double gstRate = 18.0;
        double gstAmount = Math.round((baseAmount * (gstRate / 100.0)) * 100.0) / 100.0;
        double totalAmount = baseAmount + gstAmount;

        String invNum = "INV-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase();

        Invoice invoice = new Invoice(
                invNum,
                joining.getId(),
                joining.getCandidateName(),
                joining.getClientName(),
                joining.getVendorName(),
                pct,
                ctc,
                baseAmount,
                gstRate,
                gstAmount,
                totalAmount,
                LocalDate.now().plusDays(30)
        );

        Invoice saved = invoiceRepository.save(invoice);

        auditLogService.log("INVOICE_GENERATED", "Invoice", saved.getId(), performedBy,
                "Generated invoice " + saved.getInvoiceNumber() + " for " + saved.getClientName() + " by " + saved.getVendorName() + " Total: ₹" + saved.getTotalAmount());
        notificationService.notifyRole("SUPER_ADMIN", "Invoice Pending Approval",
                "Invoice " + saved.getInvoiceNumber() + " submitted for approval.");

        return saved;
    }

    public Invoice approveInvoice(Long id, String performedBy) {
        Invoice invoice = getInvoiceById(id);
        invoice.setStatus(InvoiceStatus.APPROVED);
        Invoice updated = invoiceRepository.save(invoice);

        auditLogService.log("INVOICE_APPROVED", "Invoice", updated.getId(), performedBy,
                "Approved invoice " + updated.getInvoiceNumber() + " and shared with client: " + updated.getClientName());
        notificationService.notifyRole("CLIENT_ADMIN", "New Invoice from Vendor",
                "Invoice " + updated.getInvoiceNumber() + " from " + updated.getVendorName() + " is ready for payment.");

        return updated;
    }

    public Payment recordPayment(Long invoiceId, Double amount, String method, String referenceNumber, String performedBy) {
        Invoice invoice = getInvoiceById(invoiceId);

        Payment payment = new Payment(invoiceId, amount, LocalDate.now(), method, referenceNumber);
        Payment saved = paymentRepository.save(payment);

        invoice.setPaidAmount(invoice.getPaidAmount() + amount);
        if (invoice.getPaidAmount() >= invoice.getTotalAmount()) {
            invoice.setStatus(InvoiceStatus.PAID);
        }
        invoiceRepository.save(invoice);

        auditLogService.log("PAYMENT_RECORDED", "Payment", saved.getId(), performedBy,
                "Recorded payment of ₹" + amount + " for invoice " + invoice.getInvoiceNumber() + " via " + method);
        notificationService.notifyRole("VENDOR_ADMIN", "Payment Received",
                "Payment of ₹" + amount + " received for invoice " + invoice.getInvoiceNumber());

        return saved;
    }
}
