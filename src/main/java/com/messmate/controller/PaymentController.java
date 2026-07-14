package com.messmate.controller;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.messmate.entity.Attendance;
import com.messmate.entity.Customer;
import com.messmate.entity.OwnerScanner;
import com.messmate.entity.Payment;
import com.messmate.repository.AttendanceRepository;
import com.messmate.repository.CustomerMessDetailsRepository;
import com.messmate.repository.CustomerRepository;
import com.messmate.repository.OwnerScannerRepository;
import com.messmate.repository.PaymentRepository;

import jakarta.servlet.http.HttpSession;

@Controller
public class PaymentController {

    @Autowired private AttendanceRepository attendanceRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private OwnerScannerRepository ownerScannerRepository;
    @Autowired private CustomerMessDetailsRepository customerMessRepository;
    @Autowired private CustomerRepository customerRepository;

    @GetMapping("/customer/payment")
    public String paymentPage(HttpSession session, Model model) {

        String customerName = (String) session.getAttribute("customerName");
        if (customerName == null) {
            // Came from a WhatsApp payment link without an active session —
            // remember this page so login sends them straight back here.
            session.setAttribute("postLoginRedirect", "/customer/payment");
            return "redirect:/customer/login";
        }

        List<Attendance> list = attendanceRepository.findByCustomerName(customerName);

        double totalAmount = 0;
        int totalAttendance = 0;

        for (Attendance att : list) {
            totalAmount    += att.getAmount()          == null ? 0 : att.getAmount();
            totalAttendance += att.getTotalAttendance() == null ? 0 : att.getTotalAttendance();
        }

        // Get the customer's actual mess membership record first — this is the
        // reliable source for messName and phone. Relying on Attendance records
        // for messName breaks the QR/UPI scanner whenever the customer hasn't
        // had any attendance marked yet this cycle (list would be empty).
        com.messmate.entity.CustomerMessDetails cmd = customerMessRepository.findByFullName(customerName).orElse(null);

        String messName = cmd != null && cmd.getMessName() != null ? cmd.getMessName() : "";
        if (messName.isEmpty() && !list.isEmpty()) {
            // fallback: derive from attendance if the membership record is missing
            messName = list.get(list.size() - 1).getMessName();
        }

        String qrImage = "";
        String upiId   = "";
        OwnerScanner scanner = ownerScannerRepository.findByMessName(messName).orElse(null);
        if (scanner != null) {
            qrImage = scanner.getQrImage();
            upiId   = scanner.getUpiId();
        }

        // Get phone from CustomerMessDetails (most reliable)
        String phone = cmd != null && cmd.getPhone() != null ? cmd.getPhone() : "";
        if (phone.isEmpty()) {
            Customer customer = customerRepository.findByFullName(customerName).orElse(null);
            phone = customer != null && customer.getPhone() != null ? customer.getPhone() : "";
        }

        // Check if already paid this month
        String billMonth = YearMonth.now().toString();
        Payment existingPayment = paymentRepository
                .findByCustomerNameAndBillMonth(customerName, billMonth).orElse(null);

        model.addAttribute("customerName",    customerName);
        model.addAttribute("messName",        messName);
        model.addAttribute("totalAmount",     totalAmount);
        model.addAttribute("totalAttendance", totalAttendance);
        model.addAttribute("customerPhone",   phone);
        model.addAttribute("qrImage",         qrImage);
        model.addAttribute("upiId",           upiId);
        model.addAttribute("alreadyPaid",     existingPayment != null && "PAID".equals(existingPayment.getPaymentStatus()));
        model.addAttribute("existingPayment", existingPayment);

        return "customer/payment";
    }

    @PostMapping("/customer/payment-success")
    public String paymentSuccess(HttpSession session, Model model) {

        String customerName = (String) session.getAttribute("customerName");
        if (customerName == null) return "redirect:/customer/login";

        List<Attendance> list = attendanceRepository.findByCustomerName(customerName);

        double totalAmount = 0;
        String messName = "";
        for (Attendance att : list) {
            messName    = att.getMessName();
            totalAmount += att.getAmount() == null ? 0 : att.getAmount();
        }

        String billMonth = YearMonth.now().toString();

        // Update existing bill record (if the owner already sent one) or create a new one.
        // Either way, a successful QR payment always settles it as ONLINE / PAID.
        Payment existing = paymentRepository
                .findByCustomerNameAndBillMonth(customerName, billMonth).orElse(null);
        if (existing != null) {
            if (!"PAID".equals(existing.getPaymentStatus())) {
                existing.setAmount(totalAmount);
                existing.setPaymentMode("ONLINE");
                existing.setPaymentStatus("PAID");
                existing.setBillSent(true);
                existing.setPaymentDate(LocalDateTime.now());
                paymentRepository.save(existing);
            }
        } else {
            Payment payment = new Payment();
            payment.setCustomerName(customerName);
            payment.setMessName(messName);
            payment.setAmount(totalAmount);
            payment.setPaymentMode("ONLINE");
            payment.setPaymentStatus("PAID");
            payment.setBillSent(true);
            payment.setBillMonth(billMonth);
            payment.setPaymentDate(LocalDateTime.now());
            paymentRepository.save(payment);
        }

        model.addAttribute("messName",    messName);
        model.addAttribute("amount",      totalAmount);
        model.addAttribute("paymentMode", "ONLINE");
        return "customer/payment-success";
    }

    // NOTE: Cash payments are recorded only by the Owner (see OwnerPaymentController).
    // The customer-initiated cash endpoint has been intentionally removed.

    @GetMapping("/customer/payment-history")
    public String paymentHistory(HttpSession session, Model model) {

        String customerName = (String) session.getAttribute("customerName");
        if (customerName == null) return "redirect:/customer/login";

        List<Payment> payments = paymentRepository.findByCustomerName(customerName);

        double totalPaid = 0.0;
        String lastMonth = null;
        for (Payment p : payments) {
            totalPaid += p.getAmount() == null ? 0 : p.getAmount();
            lastMonth  = p.getBillMonth();
        }

        model.addAttribute("payments",  payments);
        model.addAttribute("totalPaid", totalPaid);
        model.addAttribute("lastMonth", lastMonth);

        return "customer/payment-history";
    }

    @GetMapping("/customer/payment-history/download-pdf")
    public void downloadPaymentHistoryPdf(HttpSession session, jakarta.servlet.http.HttpServletResponse response) throws Exception {

        String customerName = (String) session.getAttribute("customerName");
        if (customerName == null) return;

        List<Payment> payments = paymentRepository.findByCustomerName(customerName);
        String messName = !payments.isEmpty() ? payments.get(0).getMessName() : "";

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition",
                "attachment; filename=PaymentHistory_" + customerName.replace(" ", "_") + ".pdf");

        com.itextpdf.text.Document doc = new com.itextpdf.text.Document(com.itextpdf.text.PageSize.A4, 50, 50, 50, 50);
        com.itextpdf.text.pdf.PdfWriter writer = com.itextpdf.text.pdf.PdfWriter.getInstance(doc, response.getOutputStream());
        doc.open();

        com.messmate.service.PdfBrandingUtil.drawHeaderBanner(writer, doc, messName, "Payment History Statement");

        com.itextpdf.text.pdf.PdfPTable table = new com.itextpdf.text.pdf.PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{2.2f, 1.4f, 1.4f, 1.6f});
        table.setSpacingBefore(6f);
        table.setSpacingAfter(14f);

        com.itextpdf.text.Font headFont = com.itextpdf.text.FontFactory.getFont(
                com.itextpdf.text.FontFactory.HELVETICA_BOLD, 10.5f, com.itextpdf.text.BaseColor.WHITE);
        for (String h : new String[]{"Bill Month", "Amount", "Mode", "Status"}) {
            com.itextpdf.text.pdf.PdfPCell hc = new com.itextpdf.text.pdf.PdfPCell(new com.itextpdf.text.Phrase(h, headFont));
            hc.setBackgroundColor(com.messmate.service.PdfBrandingUtil.BRAND_DARK);
            hc.setPadding(8);
            table.addCell(hc);
        }

        com.itextpdf.text.Font cellFont = com.itextpdf.text.FontFactory.getFont(com.itextpdf.text.FontFactory.HELVETICA, 10);
        double totalPaid = 0.0;
        for (Payment p : payments) {
            table.addCell(cell(p.getBillMonth(), cellFont));
            table.addCell(cell("₹" + Math.round(p.getAmount() == null ? 0 : p.getAmount()), cellFont));
            table.addCell(cell(p.getPaymentMode(), cellFont));
            table.addCell(cell(p.getPaymentStatus(), cellFont));
            totalPaid += p.getAmount() == null ? 0 : p.getAmount();
        }
        doc.add(table);

        doc.add(com.messmate.service.PdfBrandingUtil.amountBox(
                "Total Paid", "₹ " + String.format("%.0f", totalPaid),
                com.messmate.service.PdfBrandingUtil.BRAND_GREEN));

        com.messmate.service.PdfBrandingUtil.addFooter(doc, "Thank you for using MessMate!");
        doc.close();
    }

    private com.itextpdf.text.pdf.PdfPCell cell(String text, com.itextpdf.text.Font font) {
        com.itextpdf.text.pdf.PdfPCell c = new com.itextpdf.text.pdf.PdfPCell(new com.itextpdf.text.Phrase(text != null ? text : "-", font));
        c.setPadding(7);
        return c;
    }
}
