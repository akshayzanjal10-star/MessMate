package com.messmate.controller;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.messmate.entity.Attendance;
import com.messmate.entity.CustomerMessDetails;
import com.messmate.entity.Payment;
import com.messmate.repository.AttendanceRepository;
import com.messmate.repository.CustomerMessDetailsRepository;
import com.messmate.repository.PaymentRepository;

import jakarta.servlet.http.HttpSession;

@Controller
public class MonthlyStatusController {

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private CustomerMessDetailsRepository customerMessRepository;

    // ── DTO — ek row = ek customer ka ek month ka status ──
    public static class MonthlyStatusRow {
        private String customerName;
        private String monthName;
        private String billMonth;      // "2026-06"
        private int    totalLunch;
        private int    totalDinner;
        private int    totalAttendance;
        private double totalAmount;
        private String paymentStatus;  // PAID / CASH / PENDING
        private String paymentMode;

        public String getCustomerName()    { return customerName; }
        public String getMonthName()       { return monthName; }
        public String getBillMonth()       { return billMonth; }
        public int    getTotalLunch()      { return totalLunch; }
        public int    getTotalDinner()     { return totalDinner; }
        public int    getTotalAttendance() { return totalAttendance; }
        public double getTotalAmount()     { return totalAmount; }
        public String getPaymentStatus()   { return paymentStatus; }
        public String getPaymentMode()     { return paymentMode; }
    }

    // ─────────────────────────────────────────────
    // OWNER: /owner/monthly-status
    // Saare customers — saare months — ek line each
    // ─────────────────────────────────────────────
    @GetMapping("/owner/monthly-status")
    public String ownerMonthlyStatus(HttpSession session, Model model) {

        String ownerMessName = (String) session.getAttribute("messName");
        if (ownerMessName == null || ownerMessName.isEmpty()) {
            return "redirect:/owner/login";
        }

        // Pending count must reflect ONLY the current month — not accumulate
        // across every historical month a customer has attendance for.
        String currentBillMonth = YearMonth.now().toString();

        // Is mess ke saare customers
        List<CustomerMessDetails> customers =
                customerMessRepository.findByMessName(ownerMessName);

        List<MonthlyStatusRow> rows = new ArrayList<>();

        // Summary totals
        double grandTotalAmount    = 0.0;
        int    grandTotalPaid      = 0;
        int    grandTotalPending   = 0;
        int    grandTotalCash      = 0;

        for (CustomerMessDetails c : customers) {
            String cName = c.getFullName();

            // Us customer ke saare attendance records (all months)
            List<Attendance> allAtt =
                    attendanceRepository.findByCustomerName(cName);

            // Month-wise group karo
            List<String> months = getDistinctMonths(allAtt);

            for (String monthName : months) {
                // Us month ki attendance
                List<Attendance> monthAtt =
                        attendanceRepository.findByCustomerNameAndMonthName(
                                cName, monthName);

                int    lunch   = 0, dinner = 0, total = 0;
                double amount  = 0.0;

                for (Attendance att : monthAtt) {
                    lunch  += att.getLunchCount()      == null ? 0 : att.getLunchCount();
                    dinner += att.getDinnerCount()     == null ? 0 : att.getDinnerCount();
                    total  += att.getTotalAttendance() == null ? 0 : att.getTotalAttendance();
                    amount += att.getAmount()          == null ? 0 : att.getAmount();
                }

                // billMonth format derive karo from monthName
                String billMonth = getBillMonth(monthName);

                // Payment status
                Payment payment = paymentRepository
                        .findByCustomerNameAndBillMonth(cName, billMonth)
                        .orElse(null);

                MonthlyStatusRow row = new MonthlyStatusRow();
                row.customerName    = cName;
                row.monthName       = monthName;
                row.billMonth       = billMonth;
                row.totalLunch      = lunch;
                row.totalDinner     = dinner;
                row.totalAttendance = total;
                row.totalAmount     = amount;

                if (payment != null && "PAID".equals(payment.getPaymentStatus())) {
                    row.paymentStatus = "PAID";
                    row.paymentMode   = payment.getPaymentMode();
                    grandTotalPaid++;
                } else if (payment != null && Boolean.TRUE.equals(payment.getBillSent())) {
                    row.paymentStatus = payment.getPaymentStatus(); // PENDING / UNPAID
                    row.paymentMode   = null;
                    if (billMonth.equals(currentBillMonth)) {
                        grandTotalPending++;
                    }
                } else {
                    // Bill hasn't been sent to the customer yet — never show as Pending
                    row.paymentStatus = "NOT_SENT";
                    row.paymentMode   = null;
                }

                grandTotalAmount += amount;
                rows.add(row);
            }
        }

        model.addAttribute("statusRows",          rows);
        model.addAttribute("ownerMessName",        ownerMessName);
        model.addAttribute("grandTotalAmount",     grandTotalAmount);
        model.addAttribute("grandTotalPaid",       grandTotalPaid);
        model.addAttribute("grandTotalPending",    grandTotalPending);
        model.addAttribute("grandTotalCash",       grandTotalCash);
        model.addAttribute("totalCustomers",       customers.size());

        return "owner/monthly-status";
    }

    // ─────────────────────────────────────────────
    // CUSTOMER: /customer/monthly-status
    // Apne saare months ka status
    // ─────────────────────────────────────────────
    @GetMapping("/customer/monthly-status")
    public String customerMonthlyStatus(HttpSession session, Model model) {

        String customerName = (String) session.getAttribute("customerName");
        if (customerName == null || customerName.isEmpty()) {
            return "redirect:/customer/login";
        }

        List<Attendance> allAtt =
                attendanceRepository.findByCustomerName(customerName);

        List<String> months = getDistinctMonths(allAtt);
        List<MonthlyStatusRow> rows = new ArrayList<>();

        // Pending amount must reflect ONLY the current month
        String currentBillMonth = YearMonth.now().toString();

        double totalPaidAmount   = 0.0;
        double totalPendingAmount = 0.0;

        for (String monthName : months) {
            List<Attendance> monthAtt =
                    attendanceRepository.findByCustomerNameAndMonthName(
                            customerName, monthName);

            int    lunch = 0, dinner = 0, total = 0;
            double amount = 0.0;

            for (Attendance att : monthAtt) {
                lunch  += att.getLunchCount()      == null ? 0 : att.getLunchCount();
                dinner += att.getDinnerCount()     == null ? 0 : att.getDinnerCount();
                total  += att.getTotalAttendance() == null ? 0 : att.getTotalAttendance();
                amount += att.getAmount()          == null ? 0 : att.getAmount();
            }

            String billMonth = getBillMonth(monthName);

            Payment payment = paymentRepository
                    .findByCustomerNameAndBillMonth(customerName, billMonth)
                    .orElse(null);

            MonthlyStatusRow row = new MonthlyStatusRow();
            row.customerName    = customerName;
            row.monthName       = monthName;
            row.billMonth       = billMonth;
            row.totalLunch      = lunch;
            row.totalDinner     = dinner;
            row.totalAttendance = total;
            row.totalAmount     = amount;

            if (payment != null && "PAID".equals(payment.getPaymentStatus())) {
                row.paymentStatus = "PAID";
                row.paymentMode   = payment.getPaymentMode();
                totalPaidAmount  += amount;
            } else if (payment != null && Boolean.TRUE.equals(payment.getBillSent())) {
                row.paymentStatus = payment.getPaymentStatus(); // PENDING / UNPAID
                row.paymentMode   = null;
                if (billMonth.equals(currentBillMonth)) {
                    totalPendingAmount += amount;
                }
            } else {
                // Bill hasn't been sent yet — never show as Pending
                row.paymentStatus = "NOT_SENT";
                row.paymentMode   = null;
            }

            rows.add(row);
        }

        model.addAttribute("statusRows",           rows);
        model.addAttribute("customerName",         customerName);
        model.addAttribute("totalPaidAmount",      totalPaidAmount);
        model.addAttribute("totalPendingAmount",   totalPendingAmount);
        model.addAttribute("totalMonths",          rows.size());

        return "customer/monthly-status";
    }

    // ── Helper: attendance list se distinct month names nikalo ──
    private List<String> getDistinctMonths(List<Attendance> attList) {
        List<String> months = new ArrayList<>();
        for (Attendance att : attList) {
            String m = att.getMonthName();
            if (m != null && !months.contains(m)) {
                months.add(m);
            }
        }
        return months;
    }

    // ── Helper: "JUNE" → "2026-06" format ──
    private String getBillMonth(String monthName) {
        int year = LocalDate.now().getYear();
        try {
            // Month number nikalo
            java.time.Month m = java.time.Month.valueOf(monthName.toUpperCase());
            return year + "-" + String.format("%02d", m.getValue());
        } catch (Exception e) {
            return YearMonth.now().toString();
        }
    }
}
