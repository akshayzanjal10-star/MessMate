package com.messmate.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.messmate.entity.Attendance;
import com.messmate.entity.CustomerMessDetails;
import com.messmate.entity.LeaveRequest;
import com.messmate.entity.OwnerScanner;
import com.messmate.repository.AttendanceRepository;
import com.messmate.repository.CustomerMessDetailsRepository;
import com.messmate.repository.LeaveRequestRepository;
import com.messmate.repository.OwnerScannerRepository;
import com.messmate.repository.PaymentRepository;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;

@Controller
public class LeaveRequestController {

    @Autowired private LeaveRequestRepository        leaveRequestRepository;
    @Autowired private CustomerMessDetailsRepository customerMessRepository;
    @Autowired private AttendanceRepository          attendanceRepository;
    @Autowired private OwnerScannerRepository        ownerScannerRepository;
    @Autowired private PaymentRepository             paymentRepository;

    // Public base URL of the deployed app (e.g. https://messmate.up.railway.app).
    // Set the APP_BASE_URL environment variable when deploying; defaults to
    // localhost for local development.
    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @GetMapping("/customer/leave")
    public String leavePage(HttpSession session, Model model) {
        String customerName = (String) session.getAttribute("customerName");
        if (customerName == null) return "redirect:/customer/login";

        LeaveRequest existing = leaveRequestRepository
                .findByCustomerNameAndStatus(customerName, "PENDING").orElse(null);
        if (existing == null)
            existing = leaveRequestRepository
                    .findByCustomerNameAndStatus(customerName, "ACCEPTED").orElse(null);

        model.addAttribute("customerName",    customerName);
        model.addAttribute("existingRequest", existing);
        return "customer/leave-mess";
    }

    @PostMapping("/customer/leave/submit")
    public String submitLeave(@RequestParam String reason, HttpSession session, Model model) {
        String customerName = (String) session.getAttribute("customerName");
        if (customerName == null) return "redirect:/customer/login";

        LeaveRequest existing = leaveRequestRepository
                .findByCustomerNameAndStatus(customerName, "PENDING").orElse(null);
        if (existing != null) {
            model.addAttribute("customerName",    customerName);
            model.addAttribute("existingRequest", existing);
            model.addAttribute("error", "You already have a pending leave request.");
            return "customer/leave-mess";
        }

        CustomerMessDetails cmd = customerMessRepository.findByFullName(customerName).orElse(null);
        String messName = cmd != null ? cmd.getMessName() : "";
        String phone    = cmd != null ? cmd.getPhone()    : "";

        // NOTE: Customers are allowed to submit a leave request even with a
        // pending bill — they just see a reminder on their dashboard. The
        // owner is responsible for sending/collecting the pending bill
        // before actually approving (finalizing) the leave.
        LeaveRequest req = new LeaveRequest();
        req.setCustomerName(customerName);
        req.setMessName(messName);
        req.setPhone(phone);
        req.setReason(reason);
        req.setStatus("PENDING");
        req.setRequestDate(LocalDateTime.now());
        leaveRequestRepository.save(req);

        model.addAttribute("customerName",    customerName);
        model.addAttribute("success", "Leave request submitted! Owner will review it soon.");
        model.addAttribute("existingRequest", req);
        return "customer/leave-mess";
    }

    @GetMapping("/owner/leave-requests")
    public String ownerLeaveRequests(HttpSession session, Model model) {
        String messName = (String) session.getAttribute("messName");
        if (messName == null) return "redirect:/owner/login";

        List<LeaveRequest> pending  = leaveRequestRepository.findByMessNameAndStatus(messName, "PENDING");
        List<LeaveRequest> accepted = leaveRequestRepository.findByMessNameAndStatus(messName, "ACCEPTED");
        List<LeaveRequest> all      = leaveRequestRepository.findByMessName(messName);

        model.addAttribute("pendingRequests",  pending);
        model.addAttribute("allRequests",      all);
        model.addAttribute("totalPending",     pending.size());
        model.addAttribute("totalAccepted",    accepted.size());
        model.addAttribute("totalRequests",    all.size());
        model.addAttribute("messName",         messName);
        return "owner/leave-requests";
    }

    // ----- FINALIZE: owner confirms final settlement, customer is removed from the mess -----
    @PostMapping("/owner/leave-requests/finalize/{id}")
    public String finalizeLeave(@PathVariable Long id, HttpSession session, Model model) {
        String messName = (String) session.getAttribute("messName");
        if (messName == null) return "redirect:/owner/login";

        LeaveRequest req = leaveRequestRepository.findById(id).orElse(null);
        if (req == null || !"ACCEPTED".equals(req.getStatus())) {
            return "redirect:/owner/leave-requests";
        }

        // Customer must have cleared all dues before they can actually leave
        String billMonth = java.time.YearMonth.now().toString();
        com.messmate.entity.Payment currentPayment = paymentRepository
                .findByCustomerNameAndBillMonth(req.getCustomerName(), billMonth).orElse(null);
        if (currentPayment == null || !"PAID".equals(currentPayment.getPaymentStatus())) {
            return "redirect:/owner/leave-requests/bill/" + id + "?duesPending";
        }

        req.setStatus("COMPLETED");
        req.setActionDate(LocalDateTime.now());
        leaveRequestRepository.save(req);

        customerMessRepository.findByFullName(req.getCustomerName())
                .ifPresent(customerMessRepository::delete);

        return "redirect:/owner/leave-requests?finalized";
    }

    @GetMapping("/owner/leave-requests/accept/{id}")
    public String acceptLeave(@PathVariable Long id, HttpSession session) {
        String messName = (String) session.getAttribute("messName");
        if (messName == null) return "redirect:/owner/login";
        LeaveRequest req = leaveRequestRepository.findById(id).orElse(null);
        if (req != null) {
            req.setStatus("ACCEPTED");
            req.setActionDate(LocalDateTime.now());
            leaveRequestRepository.save(req);
        }
        return "redirect:/owner/leave-requests/bill/" + id;
    }

    @PostMapping("/owner/leave-requests/reject/{id}")
    public String rejectLeave(@PathVariable Long id, HttpSession session) {
        String messName = (String) session.getAttribute("messName");
        if (messName == null) return "redirect:/owner/login";
        LeaveRequest req = leaveRequestRepository.findById(id).orElse(null);
        if (req != null) {
            req.setStatus("REJECTED");
            req.setActionDate(LocalDateTime.now());
            leaveRequestRepository.save(req);
        }
        return "redirect:/owner/leave-requests";
    }

    @GetMapping("/owner/leave-requests/bill/{id}")
    public String leaveBillPage(@PathVariable Long id, HttpSession session, Model model) {
        String messName = (String) session.getAttribute("messName");
        if (messName == null) return "redirect:/owner/login";

        LeaveRequest req = leaveRequestRepository.findById(id).orElse(null);
        if (req == null) return "redirect:/owner/leave-requests";

        List<Attendance> attList = attendanceRepository.findByCustomerName(req.getCustomerName());
        int totalLunch = 0, totalDinner = 0, totalAtt = 0;
        double totalAmount = 0.0;
        for (Attendance a : attList) {
            totalLunch  += a.getLunchCount()     == null ? 0 : a.getLunchCount();
            totalDinner += a.getDinnerCount()    == null ? 0 : a.getDinnerCount();
            totalAtt    += a.getTotalAttendance()== null ? 0 : a.getTotalAttendance();
            totalAmount += a.getAmount()         == null ? 0 : a.getAmount();
        }

        OwnerScanner scanner = ownerScannerRepository.findByMessName(messName).orElse(null);

        String billMonth = java.time.YearMonth.now().toString();
        com.messmate.entity.Payment currentPayment = paymentRepository
                .findByCustomerNameAndBillMonth(req.getCustomerName(), billMonth).orElse(null);
        boolean duesCleared = currentPayment != null && "PAID".equals(currentPayment.getPaymentStatus());

        model.addAttribute("duesCleared",     duesCleared);
        model.addAttribute("billMonth",       billMonth);
        model.addAttribute("leaveRequest",    req);
        model.addAttribute("totalLunch",      totalLunch);
        model.addAttribute("totalDinner",     totalDinner);
        model.addAttribute("totalAttendance", totalAtt);
        model.addAttribute("totalAmount",     totalAmount);
        model.addAttribute("upiId",           scanner != null ? scanner.getUpiId()   : "");
        model.addAttribute("ownerPhone",      scanner != null ? scanner.getPhone()   : "");
        model.addAttribute("paymentLink",     baseUrl + "/customer/payment");
        return "owner/leave-bill";
    }

    @GetMapping("/owner/leave-requests/download-pdf/{id}")
    public void downloadLeavePdf(@PathVariable Long id, HttpServletResponse response) throws Exception {
        LeaveRequest req = leaveRequestRepository.findById(id).orElse(null);
        if (req == null) return;

        List<Attendance> attList = attendanceRepository.findByCustomerName(req.getCustomerName());
        int totalLunch = 0, totalDinner = 0, totalAtt = 0;
        double totalAmount = 0.0;
        for (Attendance a : attList) {
            totalLunch  += a.getLunchCount()     == null ? 0 : a.getLunchCount();
            totalDinner += a.getDinnerCount()    == null ? 0 : a.getDinnerCount();
            totalAtt    += a.getTotalAttendance()== null ? 0 : a.getTotalAttendance();
            totalAmount += a.getAmount()         == null ? 0 : a.getAmount();
        }

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition",
                "attachment; filename=FinalBill_" + req.getCustomerName().replace(" ","_") + ".pdf");

        Document doc = new Document(PageSize.A4, 50, 50, 50, 50);
        PdfWriter writer = PdfWriter.getInstance(doc, response.getOutputStream());
        doc.open();

        com.messmate.service.PdfBrandingUtil.drawHeaderBanner(writer, doc, req.getMessName(), "Final Leave Settlement Bill");

        PdfPTable table = com.messmate.service.PdfBrandingUtil.infoTable();
        com.messmate.service.PdfBrandingUtil.addRow(table, "Customer Name", req.getCustomerName());
        com.messmate.service.PdfBrandingUtil.addRow(table, "Mess Name",     req.getMessName());
        com.messmate.service.PdfBrandingUtil.addRow(table, "Phone",         req.getPhone());
        com.messmate.service.PdfBrandingUtil.addRow(table, "Leave Date",    req.getActionDate()!=null?req.getActionDate().toLocalDate().toString():"N/A");
        com.messmate.service.PdfBrandingUtil.addRow(table, "Total Lunch",   String.valueOf(totalLunch));
        com.messmate.service.PdfBrandingUtil.addRow(table, "Total Dinner",  String.valueOf(totalDinner));
        com.messmate.service.PdfBrandingUtil.addRow(table, "Total Days",    String.valueOf(totalAtt));
        doc.add(table);

        doc.add(com.messmate.service.PdfBrandingUtil.amountBox(
                "Final Amount Due", "₹ " + String.format("%.0f", totalAmount),
                com.messmate.service.PdfBrandingUtil.BRAND_GREEN));

        com.messmate.service.PdfBrandingUtil.addFooter(doc, "Thank you for being with us! We hope to see you again.");
        doc.close();
    }
}
