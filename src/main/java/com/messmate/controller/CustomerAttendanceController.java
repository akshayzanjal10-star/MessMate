package com.messmate.controller;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.messmate.entity.Attendance;
import com.messmate.repository.AttendanceRepository;

import jakarta.servlet.http.HttpSession;

@Controller
public class CustomerAttendanceController {

    @Autowired
    private AttendanceRepository attendanceRepository;

    // ─────────────────────────────────────────────
    // GET: Customer ka apna attendance — current month only
    // URL: /customer/my-attendance
    // ─────────────────────────────────────────────
    @GetMapping("/customer/my-attendance")
    public String myAttendance(HttpSession session, Model model) {

        // Session se customer name lo
        String customerName = (String) session.getAttribute("customerName");
        if (customerName == null || customerName.isEmpty()) {
            return "redirect:/customer/login";
        }

        // Current month name (JUNE, JULY, etc.)
        String currentMonth = LocalDate.now()
                .getMonth()
                .getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                .toUpperCase();

        // Sirf current month ki attendance
        List<Attendance> attendanceList =
                attendanceRepository.findByCustomerNameAndMonthName(
                        customerName, currentMonth);

        // Month-wise totals calculate karo
        int    monthLunch  = 0;
        int    monthDinner = 0;
        int    monthTotal  = 0;
        double monthAmount = 0.0;

        for (Attendance att : attendanceList) {
            monthLunch  += att.getLunchCount()      == null ? 0 : att.getLunchCount();
            monthDinner += att.getDinnerCount()     == null ? 0 : att.getDinnerCount();
            monthTotal  += att.getTotalAttendance() == null ? 0 : att.getTotalAttendance();
            monthAmount += att.getAmount()          == null ? 0 : att.getAmount();
        }

        model.addAttribute("currentMonth",   currentMonth);
        model.addAttribute("attendanceList", attendanceList);
        model.addAttribute("monthLunch",     monthLunch);
        model.addAttribute("monthDinner",    monthDinner);
        model.addAttribute("monthTotal",     monthTotal);
        model.addAttribute("monthAmount",    monthAmount);

        return "customer/my-attendance"; // templates/customer/my-attendance.html
    }
}
