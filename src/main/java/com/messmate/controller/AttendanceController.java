package com.messmate.controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.messmate.entity.Attendance;
import com.messmate.entity.Customer;
import com.messmate.entity.MessDetails;
import com.messmate.entity.CustomerMessDetails;
import com.messmate.repository.AttendanceRepository;
import com.messmate.repository.MessDetailsRepository;
import com.messmate.repository.CustomerMessDetailsRepository;
import com.messmate.repository.CustomerRepository;

import jakarta.servlet.http.HttpSession;

import java.time.YearMonth;

@Controller
public class AttendanceController {

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private MessDetailsRepository messDetailsRepository;

    @Autowired
    private CustomerMessDetailsRepository customerMessRepository;

    @Autowired
    private CustomerRepository customerRepository;

    // ─────────────────────────────────────────────
    // GET: Attendance page
    // ─────────────────────────────────────────────
    @GetMapping("/owner/attendance")
    public String attendancePage(
            HttpSession session,
            Model model) {

        // Owner session se messName lo
        String ownerMessName = (String) session.getAttribute("messName");
        if (ownerMessName == null || ownerMessName.isEmpty()) {
            // Fallback: DB se pehli mess lo
            List<MessDetails> allMess = messDetailsRepository.findAll();
            if (!allMess.isEmpty()) {
                ownerMessName = allMess.get(0).getMessName();
            }
        }

        // Sirf is mess ke customers dikhao
        List<CustomerMessDetails> cmdList =
                customerMessRepository.findByMessName(ownerMessName);

        // Attendance object for month/date defaults
        Attendance attendance = new Attendance();

        String currentMonth = LocalDate.now()
                .getMonth()
                .getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                .toUpperCase();

        String currentDate = LocalDate.now()
                .format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));

        attendance.setMonthName(currentMonth);
        attendance.setAttendanceDate(currentDate);

        // Current month total days
        YearMonth ym = YearMonth.now();
        int totalDays = ym.lengthOfMonth();

        model.addAttribute("attendance",  attendance);
        model.addAttribute("messName",    ownerMessName);
        model.addAttribute("customers",   cmdList);       // owner ke customers only
        model.addAttribute("totalDays",   totalDays);
        // savedAttendance shuru mein empty — AJAX se load hoga per customer
        model.addAttribute("savedAttendance", List.of());

        return "owner/attendance";
    }

    // ─────────────────────────────────────────────
    // AJAX: Jab customer dropdown change ho
    // → us customer ki is month ki saved attendance return karo
    // ─────────────────────────────────────────────
    @GetMapping("/owner/get-saved-attendance")
    @ResponseBody
    public List<Attendance> getSavedAttendance(
            @RequestParam String customerName,
            @RequestParam String monthName) {
        return attendanceRepository
                .findByCustomerNameAndMonthName(customerName, monthName);
    }

    // ─────────────────────────────────────────────
    // POST: Save attendance
    // ─────────────────────────────────────────────
    @PostMapping("/owner/attendance/save")
    public String saveAttendance(
            HttpSession session,
            @RequestParam("customerName")   String customerName,
            @RequestParam("messName")        String messName,
            @RequestParam("monthName")       String monthName,
            @RequestParam("attendanceDate")  String attendanceDate,
            @RequestParam Map<String, String> allParams) {

        session.setAttribute("lastCustomerName", customerName);
        System.out.println("SAVE → customer=" + customerName
                + " mess=" + messName + " month=" + monthName);

        // Mess price fetch
        MessDetails mess = messDetailsRepository
                .findByMessName(messName)
                .orElse(null);

        for (int day = 1; day <= 31; day++) {

            String lunchVal  = allParams.get("lunch["  + day + "]");
            String dinnerVal = allParams.get("dinner[" + day + "]");

            boolean lunchPresent  = "Present".equals(lunchVal);
            boolean dinnerPresent = "Present".equals(dinnerVal);

            if (!lunchPresent && !dinnerPresent) continue;

            // Existing record lo ya naya banao
            Attendance att = attendanceRepository
                    .findByCustomerNameAndDayNumberAndMonthName(
                            customerName, day, monthName)
                    .orElse(new Attendance());

            String lunchTiffin  = allParams.get("lunchTiffin["  + day + "]");
            String dinnerTiffin = allParams.get("dinnerTiffin[" + day + "]");

            // Base fields hamesha set karo (new + existing dono)
            att.setCustomerName(customerName);
            att.setMessName(messName);
            att.setMonthName(monthName);
            att.setAttendanceDate(attendanceDate);
            att.setDayNumber(day);

            // Lunch
            if (lunchPresent) {
                att.setLunchAttendance("Present");
                att.setLunchCount(1);
                att.setLunchTiffin(lunchTiffin != null ? lunchTiffin : "Full");
            } else {
                att.setLunchAttendance("Absent");
                att.setLunchCount(0);
                att.setLunchTiffin(null);
            }

            // Dinner
            if (dinnerPresent) {
                att.setDinnerAttendance("Present");
                att.setDinnerCount(1);
                att.setDinnerTiffin(dinnerTiffin != null ? dinnerTiffin : "Full");
            } else {
                att.setDinnerAttendance("Absent");
                att.setDinnerCount(0);
                att.setDinnerTiffin(null);
            }

            int lc = att.getLunchCount()  == null ? 0 : att.getLunchCount();
            int dc = att.getDinnerCount() == null ? 0 : att.getDinnerCount();
            att.setTotalAttendance(lc + dc);

            // Amount calculate
            double amount = 0.0;
            if (mess != null) {
                if (lunchPresent) {
                    amount += "Half".equalsIgnoreCase(lunchTiffin)
                            ? mess.getHalfDayPrice()
                            : mess.getFullDayPrice();
                }
                if (dinnerPresent) {
                    amount += "Half".equalsIgnoreCase(dinnerTiffin)
                            ? mess.getHalfDayPrice()
                            : mess.getFullDayPrice();
                }
            } else {
                if (lunchPresent)  amount += "Half".equalsIgnoreCase(lunchTiffin)  ? 50 : 100;
                if (dinnerPresent) amount += "Half".equalsIgnoreCase(dinnerTiffin) ? 50 : 100;
            }
            att.setAmount(amount);

            attendanceRepository.save(att);
            System.out.println("  Saved day=" + day);
        }

        // Success message → same page par wapas jao (page open nahi hoga)
        return "redirect:/owner/attendance?success";
    }

    // ─────────────────────────────────────────────
    // GET: View attendance (owner ke session customer se)
    // ─────────────────────────────────────────────
    @GetMapping("/owner/view-attendance")
    public String viewAttendance(
            @RequestParam(value = "customerName", required = false) String customerName,
            HttpSession session,
            Model model) {

        // Agar param nahi → session se lo
        if (customerName == null || customerName.isEmpty()) {
            customerName = (String) session.getAttribute("lastCustomerName");
        }
        if (customerName == null || customerName.isEmpty()) {
            return "redirect:/owner/attendance";
        }
     // ✅ Sirf current month
        String currentMonth = LocalDate.now()
            .getMonth()
            .getDisplayName(TextStyle.FULL, Locale.ENGLISH)
            .toUpperCase();

        List<Attendance> list = attendanceRepository
            .findByCustomerNameAndMonthName(customerName, currentMonth);

        model.addAttribute("currentMonth", currentMonth);

        int    totalLunch  = 0;
        int    totalDinner = 0;
        double totalAmount = 0;

        for (Attendance att : list) {
            totalLunch  += att.getLunchCount()  == null ? 0 : att.getLunchCount();
            totalDinner += att.getDinnerCount() == null ? 0 : att.getDinnerCount();
            totalAmount += att.getAmount()      == null ? 0 : att.getAmount();
        }

        model.addAttribute("attendanceList", list);
        model.addAttribute("customerName",   customerName);
        model.addAttribute("totalLunch",     totalLunch);
        model.addAttribute("totalDinner",    totalDinner);
        model.addAttribute("totalAmount",    totalAmount);

        return "owner/view-attendance";
    }

    // ─────────────────────────────────────────────
    // GET: Generate Bill section (Owner Dashboard)
    // Shows the same attendance records as View Attendance,
    // but this is the ONLY place bill generation is triggered from.
    // ─────────────────────────────────────────────
    @GetMapping("/owner/generate-bill-section")
    public String generateBillSection(
            @RequestParam(value = "customerName", required = false) String customerName,
            HttpSession session,
            Model model) {

        // Owner session se messName lo
        String ownerMessName = (String) session.getAttribute("messName");
        if (ownerMessName == null || ownerMessName.isEmpty()) {
            List<MessDetails> allMess = messDetailsRepository.findAll();
            if (!allMess.isEmpty()) {
                ownerMessName = allMess.get(0).getMessName();
            }
        }

        // Sirf is mess ke customers dikhao (dropdown ke liye)
        List<CustomerMessDetails> cmdList =
                customerMessRepository.findByMessName(ownerMessName);

        // Agar param nahi diya, session se ya list ke pehle customer se lo
        if (customerName == null || customerName.isEmpty()) {
            customerName = (String) session.getAttribute("lastCustomerName");
        }
        if ((customerName == null || customerName.isEmpty()) && !cmdList.isEmpty()) {
            customerName = cmdList.get(0).getFullName();
        }
        if (customerName != null && !customerName.isEmpty()) {
            session.setAttribute("lastCustomerName", customerName);
        }

        String currentMonth = LocalDate.now()
                .getMonth()
                .getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                .toUpperCase();

        List<Attendance> list = (customerName != null && !customerName.isEmpty())
                ? attendanceRepository.findByCustomerNameAndMonthName(customerName, currentMonth)
                : List.of();

        int    totalLunch  = 0;
        int    totalDinner = 0;
        double totalAmount = 0;

        for (Attendance att : list) {
            totalLunch  += att.getLunchCount()  == null ? 0 : att.getLunchCount();
            totalDinner += att.getDinnerCount() == null ? 0 : att.getDinnerCount();
            totalAmount += att.getAmount()      == null ? 0 : att.getAmount();
        }

        model.addAttribute("customers",      cmdList);
        model.addAttribute("customerName",   customerName);
        model.addAttribute("messName",       ownerMessName);
        model.addAttribute("currentMonth",   currentMonth);
        model.addAttribute("attendanceList", list);
        model.addAttribute("totalLunch",     totalLunch);
        model.addAttribute("totalDinner",    totalDinner);
        model.addAttribute("totalAmount",    totalAmount);

        return "owner/generate-bill-section";
    }

    // ─────────────────────────────────────────────
    // AJAX: Mess name by customer name
    // ─────────────────────────────────────────────
    @GetMapping("/owner/get-mess")
    @ResponseBody
    public String getMessName(@RequestParam String customerName) {
        CustomerMessDetails customer = customerMessRepository
                .findByFullName(customerName)
                .orElse(null);
        return (customer != null) ? customer.getMessName() : "";
    }
}