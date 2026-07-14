package com.messmate.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.messmate.entity.Attendance;
import com.messmate.entity.CustomerMessDetails;
import com.messmate.entity.OwnerScanner;
import com.messmate.entity.Payment;
import com.messmate.repository.AttendanceRepository;
import com.messmate.repository.CustomerMessDetailsRepository;
import com.messmate.repository.OwnerScannerRepository;
import com.messmate.repository.PaymentRepository;

import jakarta.servlet.http.HttpSession;

@Controller
public class OwnerPaymentController {

    @Autowired private AttendanceRepository attendanceRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private CustomerMessDetailsRepository customerMessRepository;
    @Autowired private OwnerScannerRepository ownerScannerRepository;

    public static class CustomerPaymentRow {
        private Long   paymentId;
        private String customerName;
        private String messName;
        private int    totalAttendance;
        private double totalAmount;
        private String paymentStatus;
        private String paymentMode;
        private String billMonth;
        private String phone;

        public Long   getPaymentId()       { return paymentId; }
        public String getCustomerName()    { return customerName; }
        public String getMessName()        { return messName; }
        public int    getTotalAttendance() { return totalAttendance; }
        public double getTotalAmount()     { return totalAmount; }
        public String getPaymentStatus()   { return paymentStatus; }
        public String getPaymentMode()     { return paymentMode; }
        public String getBillMonth()       { return billMonth; }
        public String getPhone()           { return phone; }
    }

    @GetMapping("/owner/payments")
    public String ownerPayments(HttpSession session, Model model) {

        String ownerMessName = (String) session.getAttribute("messName");
        if (ownerMessName == null || ownerMessName.isEmpty())
            return "redirect:/owner/login";

        String currentMonth = LocalDate.now()
                .getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH).toUpperCase();
        String billMonth = YearMonth.now().toString();

        List<CustomerMessDetails> customers = customerMessRepository.findByMessName(ownerMessName);

        OwnerScanner scanner = ownerScannerRepository.findByMessName(ownerMessName).orElse(null);
        String upiId = scanner != null ? scanner.getUpiId() : "";

        List<CustomerPaymentRow> rows = new ArrayList<>();
        int    totalCustomers = 0;
        int    totalPending   = 0;
        double totalCollected = 0.0;

        for (CustomerMessDetails c : customers) {
            String cName = c.getFullName();

            List<Attendance> attList = attendanceRepository
                    .findByCustomerNameAndMonthName(cName, currentMonth);

            int    totalAtt    = 0;
            double totalAmount = 0.0;
            for (Attendance att : attList) {
                totalAtt    += att.getTotalAttendance() == null ? 0 : att.getTotalAttendance();
                totalAmount += att.getAmount()          == null ? 0 : att.getAmount();
            }

            Payment existing = paymentRepository
                    .findByCustomerNameAndBillMonth(cName, billMonth).orElse(null);

            CustomerPaymentRow row = new CustomerPaymentRow();
            row.customerName    = cName;
            row.messName        = ownerMessName;
            row.totalAttendance = totalAtt;
            row.totalAmount     = totalAmount;
            row.billMonth       = billMonth;
            row.phone           = c.getPhone();

            if (existing != null) {
                row.paymentId = existing.getId();
                if ("PAID".equals(existing.getPaymentStatus())) {
                    row.paymentStatus = "PAID"; // settled (online or cash)
                    row.paymentMode   = existing.getPaymentMode();
                    totalCollected   += totalAmount;
                } else if (Boolean.TRUE.equals(existing.getBillSent())) {
                    // Bill has been sent to the customer but not yet paid
                    row.paymentStatus = LocalDate.now().getDayOfMonth() >= 25 ? "UNPAID" : "PENDING";
                    row.paymentMode   = null;
                    totalPending++;
                } else {
                    // Record exists (e.g. amount tracked) but bill not sent yet
                    row.paymentStatus = "NOT_SENT";
                    row.paymentMode   = null;
                }
            } else {
                // No payment record at all yet — bill has not been generated/sent,
                // so it must NOT show as Pending.
                row.paymentId     = null;
                row.paymentStatus = "NOT_SENT";
                row.paymentMode   = null;
            }

            totalCustomers++;
            rows.add(row);
        }

        model.addAttribute("paymentRows",    rows);
        model.addAttribute("currentMonth",   currentMonth);
        model.addAttribute("ownerMessName",  ownerMessName);
        model.addAttribute("totalCustomers", totalCustomers);
        model.addAttribute("totalPending",   totalPending);
        model.addAttribute("totalCollected", totalCollected);
        model.addAttribute("upiId",          upiId);

        return "owner/payments";
    }

    @PostMapping("/owner/payments/mark")
    public String markPayment(
            @RequestParam("customerName") String customerName,
            @RequestParam("messName")     String messName,
            @RequestParam("totalAmount")  double totalAmount,
            @RequestParam("paymentMode")  String paymentMode,
            @RequestParam("billMonth")    String billMonth) {

        Payment existing = paymentRepository
                .findByCustomerNameAndBillMonth(customerName, billMonth).orElse(null);

        // paymentMode = ONLINE or CASH; recording a payment of either mode = PAID
        if (existing != null) {
            existing.setPaymentMode(paymentMode);
            existing.setPaymentStatus("PAID");
            existing.setBillSent(true);
            existing.setPaymentDate(LocalDateTime.now());
            paymentRepository.save(existing);
        } else {
            Payment payment = new Payment();
            payment.setCustomerName(customerName);
            payment.setMessName(messName);
            payment.setAmount(totalAmount);
            payment.setPaymentMode(paymentMode);
            payment.setPaymentStatus("PAID");
            payment.setBillSent(true);
            payment.setBillMonth(billMonth);
            payment.setPaymentDate(LocalDateTime.now());
            paymentRepository.save(payment);
        }

        return "redirect:/owner/payments?success";
    }

    // ----- SEND BILL: called when the owner sends the bill (e.g. via WhatsApp). -----
    // Only after this does the status become PENDING/UNPAID for the customer.
    @PostMapping("/owner/payments/send-bill")
    @ResponseBody
    public java.util.Map<String, Object> sendBill(
            @RequestParam("customerName") String customerName,
            @RequestParam("messName")     String messName,
            @RequestParam("totalAmount")  double totalAmount,
            @RequestParam("billMonth")    String billMonth) {

        Payment existing = paymentRepository
                .findByCustomerNameAndBillMonth(customerName, billMonth).orElse(null);

        if (existing != null) {
            // Don't downgrade an already-paid bill; otherwise just mark it sent.
            if (!"PAID".equals(existing.getPaymentStatus())) {
                existing.setBillSent(true);
                existing.setAmount(totalAmount);
                paymentRepository.save(existing);
            }
        } else {
            Payment payment = new Payment();
            payment.setCustomerName(customerName);
            payment.setMessName(messName);
            payment.setAmount(totalAmount);
            payment.setPaymentMode(null);
            payment.setPaymentStatus(LocalDate.now().getDayOfMonth() >= 25 ? "UNPAID" : "PENDING");
            payment.setBillSent(true);
            payment.setBillMonth(billMonth);
            paymentRepository.save(payment);
        }

        java.util.Map<String, Object> response = new java.util.HashMap<>();
        response.put("success", true);
        return response;
    }

    // ----- EDIT a payment record (owner can fix mode/amount/status) -----
    @PostMapping("/owner/payments/update/{id}")
    public String updatePayment(
            @PathVariable Long id,
            @RequestParam("paymentMode")   String paymentMode,
            @RequestParam("paymentStatus") String paymentStatus,
            @RequestParam("amount")        double amount,
            HttpSession session) {

        String ownerMessName = (String) session.getAttribute("messName");
        if (ownerMessName == null) return "redirect:/owner/login";

        Payment payment = paymentRepository.findById(id).orElse(null);
        if (payment != null && ownerMessName.equals(payment.getMessName())) {
            payment.setPaymentMode(paymentMode);
            payment.setPaymentStatus(paymentStatus);
            payment.setAmount(amount);
            payment.setPaymentDate(LocalDateTime.now());
            paymentRepository.save(payment);
        }
        return "redirect:/owner/payments?updated";
    }

    // ----- DELETE a payment record -----
    @PostMapping("/owner/payments/delete/{id}")
    public String deletePayment(@PathVariable Long id, HttpSession session) {

        String ownerMessName = (String) session.getAttribute("messName");
        if (ownerMessName == null) return "redirect:/owner/login";

        Payment payment = paymentRepository.findById(id).orElse(null);
        if (payment != null && ownerMessName.equals(payment.getMessName())) {
            paymentRepository.delete(payment);
        }
        return "redirect:/owner/payments?deleted";
    }
}
