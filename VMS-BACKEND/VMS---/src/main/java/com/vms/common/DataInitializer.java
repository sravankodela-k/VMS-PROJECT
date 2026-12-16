package com.vms.common;

import com.vms.allocation.Allocation;
import com.vms.allocation.AllocationRepository;
import com.vms.allocation.AllocationStatus;
import com.vms.audit.AuditLog;
import com.vms.audit.AuditLogRepository;
import com.vms.auth.Role;
import com.vms.auth.User;
import com.vms.auth.UserRepository;
import com.vms.candidate.Candidate;
import com.vms.candidate.CandidateRepository;
import com.vms.client.Client;
import com.vms.client.ClientRepository;
import com.vms.finance.*;
import com.vms.interview.Interview;
import com.vms.interview.InterviewRepository;
import com.vms.interview.InterviewStatus;
import com.vms.joining.Joining;
import com.vms.joining.JoiningRepository;
import com.vms.joining.JoiningStatus;
import com.vms.notification.Notification;
import com.vms.notification.NotificationRepository;
import com.vms.offer.Offer;
import com.vms.offer.OfferRepository;
import com.vms.offer.OfferStatus;
import com.vms.performance.VendorPerformance;
import com.vms.performance.VendorPerformanceRepository;
import com.vms.requirement.Requirement;
import com.vms.requirement.RequirementRepository;
import com.vms.requirement.RequirementStatus;
import com.vms.screening.Screening;
import com.vms.screening.ScreeningRepository;
import com.vms.submission.Submission;
import com.vms.submission.SubmissionRepository;
import com.vms.submission.SubmissionStatus;
import com.vms.vendor.Vendor;
import com.vms.vendor.VendorRepository;
import com.vms.vendor.VendorTier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final VendorRepository vendorRepository;
    private final RequirementRepository requirementRepository;
    private final AllocationRepository allocationRepository;
    private final CandidateRepository candidateRepository;
    private final SubmissionRepository submissionRepository;
    private final ScreeningRepository screeningRepository;
    private final InterviewRepository interviewRepository;
    private final OfferRepository offerRepository;
    private final JoiningRepository joiningRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final VendorPerformanceRepository performanceRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           ClientRepository clientRepository,
                           VendorRepository vendorRepository,
                           RequirementRepository requirementRepository,
                           AllocationRepository allocationRepository,
                           CandidateRepository candidateRepository,
                           SubmissionRepository submissionRepository,
                           ScreeningRepository screeningRepository,
                           InterviewRepository interviewRepository,
                           OfferRepository offerRepository,
                           JoiningRepository joiningRepository,
                           InvoiceRepository invoiceRepository,
                           PaymentRepository paymentRepository,
                           VendorPerformanceRepository performanceRepository,
                           NotificationRepository notificationRepository,
                           AuditLogRepository auditLogRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
        this.vendorRepository = vendorRepository;
        this.requirementRepository = requirementRepository;
        this.allocationRepository = allocationRepository;
        this.candidateRepository = candidateRepository;
        this.submissionRepository = submissionRepository;
        this.screeningRepository = screeningRepository;
        this.interviewRepository = interviewRepository;
        this.offerRepository = offerRepository;
        this.joiningRepository = joiningRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.performanceRepository = performanceRepository;
        this.notificationRepository = notificationRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return; // Data already initialized
        }

        System.out.println(">>> Initializing VMS Demo Seed Data...");

        String encodedPwd = passwordEncoder.encode("Password123!");

        // 1. Clients
        Client acme = new Client("Acme Technologies", "Software & Cloud Services", "https://acme.example.com",
                "hiring@acme.example.com", "+91 98765 43210", "Bangalore, India");
        acme.setStatus("APPROVED");
        acme = clientRepository.save(acme);

        Client fintech = new Client("Innovate Fintech Ltd", "Banking & Financial Services", "https://fintech.example.com",
                "hr@fintech.example.com", "+91 91234 56789", "Mumbai, India");
        fintech.setStatus("APPROVED");
        fintech = clientRepository.save(fintech);

        // 2. Vendors
        Vendor apex = new Vendor("Apex Staffing Solutions", "Rajesh Kumar", "contact@apexstaffing.com",
                "+91 99887 76655", "ABCDE1234F", "27ABCDE1234F1Z5");
        apex.setStatus("APPROVED");
        apex.setTier(VendorTier.GOLD);
        apex.setRating(4.8);
        apex.setBankAccountNumber("987654321098");
        apex.setBankIfsc("HDFC0001234");
        apex = vendorRepository.save(apex);

        Vendor nextgen = new Vendor("NextGen Talents Agency", "Sneha Rao", "partners@nextgentalents.com",
                "+91 98765 11223", "FGHIJ5678K", "29FGHIJ5678K1Z3");
        nextgen.setStatus("APPROVED");
        nextgen.setTier(VendorTier.SILVER);
        nextgen.setRating(4.2);
        nextgen.setBankAccountNumber("123456789012");
        nextgen.setBankIfsc("ICIC0005678");
        nextgen = vendorRepository.save(nextgen);

        // 3. Users for each role
        User superAdmin = new User("admin@vms.com", encodedPwd, "Super Administrator", Role.SUPER_ADMIN, "+91 90000 00001", null, "VMS Platform");
        User clientAdmin = new User("client@acme.com", encodedPwd, "Amit Sharma (Acme HR Lead)", Role.CLIENT_ADMIN, "+91 90000 00002", acme.getId(), acme.getCompanyName());
        User vendorAdmin = new User("vendor@apexstaffing.com", encodedPwd, "Rajesh Kumar (Agency Lead)", Role.VENDOR_ADMIN, "+91 90000 00003", apex.getId(), apex.getAgencyName());
        User vendorRecruiter = new User("recruiter@apexstaffing.com", encodedPwd, "Neha Verma (Agency Recruiter)", Role.VENDOR_RECRUITER, "+91 90000 00004", apex.getId(), apex.getAgencyName());
        User internalRecruiter = new User("screener@vms.com", encodedPwd, "Vikram Patel (VMS Internal Screener)", Role.INTERNAL_RECRUITER, "+91 90000 00005", null, "VMS Platform");

        userRepository.save(superAdmin);
        userRepository.save(clientAdmin);
        userRepository.save(vendorAdmin);
        userRepository.save(vendorRecruiter);
        userRepository.save(internalRecruiter);

        // 4. Requirements
        Requirement req1 = new Requirement("Senior Java Fullstack Engineer",
                "Looking for a Senior Java & React Full Stack Developer with 5+ years building distributed cloud systems.",
                acme.getId(), acme.getCompanyName(), "Java 21, Spring Boot, React, PostgreSQL", 5.0, 8.0, 1800000.0, 2500000.0,
                "Bangalore (Hybrid)", "HYBRID", 3);
        req1.setStatus(RequirementStatus.ALLOCATED);
        req1 = requirementRepository.save(req1);

        Requirement req2 = new Requirement("Lead DevOps & Cloud Architect",
                "Seeking an experienced DevOps Lead to manage multi-region Kubernetes clusters on AWS and automated CI/CD.",
                fintech.getId(), fintech.getCompanyName(), "AWS, Kubernetes, Terraform, Docker, CI/CD", 7.0, 12.0, 2800000.0, 3800000.0,
                "Mumbai (Remote)", "REMOTE", 2);
        req2.setStatus(RequirementStatus.APPROVED);
        req2 = requirementRepository.save(req2);

        // 5. Allocations
        Allocation alloc1 = new Allocation(req1.getId(), req1.getTitle(), apex.getId(), apex.getAgencyName(), LocalDate.now().plusDays(15), 5);
        alloc1.setStatus(AllocationStatus.ACCEPTED);
        alloc1 = allocationRepository.save(alloc1);

        Allocation alloc2 = new Allocation(req1.getId(), req1.getTitle(), nextgen.getId(), nextgen.getAgencyName(), LocalDate.now().plusDays(15), 5);
        alloc2.setStatus(AllocationStatus.ACCEPTED);
        alloc2 = allocationRepository.save(alloc2);

        // 6. Candidates
        Candidate cand1 = new Candidate(apex.getId(), vendorRecruiter.getId(), "Rahul Sharma", "rahul.sharma@example.com",
                "+91 98111 22334", 6.5, 1700000.0, 2200000.0, 30, "Java, Spring Boot, React, Microservices", "Bangalore", true);
        cand1.setResumeUrl("/resumes/rahul-sharma-cv.pdf");
        cand1 = candidateRepository.save(cand1);

        Candidate cand2 = new Candidate(apex.getId(), vendorRecruiter.getId(), "Priya Patel", "priya.patel@example.com",
                "+91 98222 33445", 5.0, 1500000.0, 2000000.0, 15, "Java 17, Spring Boot, React, Kafka", "Pune", true);
        cand2.setResumeUrl("/resumes/priya-patel-cv.pdf");
        cand2 = candidateRepository.save(cand2);

        Candidate cand3 = new Candidate(nextgen.getId(), null, "Ankit Verma", "ankit.verma@example.com",
                "+91 98333 44556", 8.0, 2500000.0, 3200000.0, 30, "AWS, Kubernetes, Terraform, Docker", "Hyderabad", true);
        cand3.setResumeUrl("/resumes/ankit-verma-cv.pdf");
        cand3 = candidateRepository.save(cand3);

        // 7. Submissions
        // Rahul: Completed full lifecycle -> JOINED
        Submission sub1 = new Submission(cand1.getId(), cand1.getFullName(), cand1.getEmail(),
                req1.getId(), req1.getTitle(), apex.getId(), apex.getAgencyName(), vendorRecruiter.getId());
        sub1.setStatus(SubmissionStatus.JOINED);
        sub1 = submissionRepository.save(sub1);

        // Priya: In progress -> INTERVIEW_SCHEDULED
        Submission sub2 = new Submission(cand2.getId(), cand2.getFullName(), cand2.getEmail(),
                req1.getId(), req1.getTitle(), apex.getId(), apex.getAgencyName(), vendorRecruiter.getId());
        sub2.setStatus(SubmissionStatus.INTERVIEW_SCHEDULED);
        sub2 = submissionRepository.save(sub2);

        // Ankit: Newly submitted -> SUBMITTED
        Submission sub3 = new Submission(cand3.getId(), cand3.getFullName(), cand3.getEmail(),
                req2.getId(), req2.getTitle(), nextgen.getId(), nextgen.getAgencyName(), null);
        sub3.setStatus(SubmissionStatus.SUBMITTED);
        sub3 = submissionRepository.save(sub3);

        // 8. Screenings
        Screening screen1 = new Screening(sub1.getId(), "Vikram Patel", 92, "Strong technical background, relevant stack and good communication.", "SHORTLISTED");
        screeningRepository.save(screen1);

        Screening screen2 = new Screening(sub2.getId(), "Vikram Patel", 88, "Solid experience in Java & Spring Boot. Good candidate for interview.", "SHORTLISTED");
        screeningRepository.save(screen2);

        // 9. Interviews
        Interview int1 = new Interview(sub1.getId(), sub1.getCandidateName(), "Round 1 - Technical Architecture", "TECHNICAL",
                LocalDateTime.now().minusDays(10), "ONLINE", "https://meet.google.com/xyz-tech-1", "Siddharth Sen", "interviewer@acme.com");
        int1.setStatus(InterviewStatus.PASSED);
        int1.setRating(5);
        int1.setFeedback("Excellent system design principles, very clear understanding of concurrency and caching.");
        interviewRepository.save(int1);

        Interview int2 = new Interview(sub2.getId(), sub2.getCandidateName(), "Round 1 - Core Java & React", "TECHNICAL",
                LocalDateTime.now().plusDays(2).withHour(14).withMinute(0), "ONLINE", "https://meet.google.com/priya-tech-eval",
                "Siddharth Sen", "interviewer@acme.com");
        int2.setStatus(InterviewStatus.SCHEDULED);
        interviewRepository.save(int2);

        // 10. Offers
        Offer offer1 = new Offer(sub1.getId(), sub1.getCandidateName(), acme.getCompanyName(),
                "Senior Full Stack Software Engineer", 2200000.0, LocalDate.now().minusDays(5));
        offer1.setStatus(OfferStatus.ACCEPTED);
        offer1.setOfferLetterUrl("/documents/offer_rahul_sharma.pdf");
        offer1 = offerRepository.save(offer1);

        // 11. Joinings
        Joining joining1 = new Joining(offer1.getId(), sub1.getId(), sub1.getCandidateName(),
                acme.getCompanyName(), apex.getAgencyName(), LocalDate.now().minusDays(5));
        joining1.setActualJoiningDate(LocalDate.now().minusDays(5));
        joining1.setStatus(JoiningStatus.JOINED);
        joining1.setBgvStatus("VERIFIED");
        joining1.setNotes("Candidate completed joining induction and verified all KYC/educational records.");
        joining1 = joiningRepository.save(joining1);

        // 12. Finance: Invoices & Payments
        double ctc = 2200000.0;
        double feePct = 8.33;
        double baseAmt = Math.round((ctc * (feePct / 100.0)) * 100.0) / 100.0;
        double gstAmt = Math.round((baseAmt * 0.18) * 100.0) / 100.0;
        double totalAmt = baseAmt + gstAmt;

        Invoice inv1 = new Invoice("INV-2026-001", joining1.getId(), joining1.getCandidateName(),
                acme.getCompanyName(), apex.getAgencyName(), feePct, ctc, baseAmt, 18.0, gstAmt, totalAmt, LocalDate.now().plusDays(25));
        inv1.setStatus(InvoiceStatus.PAID);
        inv1.setPaidAmount(totalAmt);
        inv1 = invoiceRepository.save(inv1);

        Payment pay1 = new Payment(inv1.getId(), totalAmt, LocalDate.now().minusDays(1), "BANK_TRANSFER", "NEFT-HDFC-9823719");
        paymentRepository.save(pay1);

        // 13. Vendor Performance Scorecard
        VendorPerformance perf1 = new VendorPerformance(apex.getId(), apex.getAgencyName(), "2026-Q4",
                15, 12, 8, 4, 4.8, VendorTier.GOLD);
        performanceRepository.save(perf1);

        VendorPerformance perf2 = new VendorPerformance(nextgen.getId(), nextgen.getAgencyName(), "2026-Q4",
                10, 6, 4, 2, 4.2, VendorTier.SILVER);
        performanceRepository.save(perf2);

        // 14. Notifications
        notificationRepository.save(new Notification(null, "SUPER_ADMIN", "System Startup", "VMS system booted successfully with seeded demo database."));
        notificationRepository.save(new Notification(null, "SUPER_ADMIN", "Payment Confirmed", "Payment of ₹" + totalAmt + " confirmed for Invoice " + inv1.getInvoiceNumber()));
        notificationRepository.save(new Notification(null, "CLIENT_ADMIN", "Upcoming Interview", "Interview with Priya Patel scheduled for " + int2.getInterviewDate()));
        notificationRepository.save(new Notification(null, "VENDOR_ADMIN", "Candidate Joined", "Rahul Sharma has successfully joined Acme Technologies!"));

        // 15. Audit Logs
        auditLogRepository.save(new AuditLog("SEED_INITIALIZATION", "System", 1L, "System", "Pre-seeded master enterprise data for demo across all 5 roles."));
        auditLogRepository.save(new AuditLog("CLIENT_APPROVED", "Client", acme.getId(), "Super Admin", "Client Acme Technologies verified and approved."));
        auditLogRepository.save(new AuditLog("VENDOR_APPROVED", "Vendor", apex.getId(), "Super Admin", "Vendor Apex Staffing Solutions approved with Tier GOLD."));
        auditLogRepository.save(new AuditLog("CANDIDATE_JOINED", "Joining", joining1.getId(), "Client Admin", "Confirmed Rahul Sharma joined on " + joining1.getActualJoiningDate()));
        auditLogRepository.save(new AuditLog("INVOICE_PAID", "Invoice", inv1.getId(), "Super Admin", "Invoice " + inv1.getInvoiceNumber() + " marked fully paid."));

        System.out.println(">>> VMS Demo Seed Data created successfully!");
    }
}
