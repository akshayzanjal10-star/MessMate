package com.messmate.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.messmate.entity.Owner;
import com.messmate.repository.AttendanceRepository;
import com.messmate.repository.CustomerMessDetailsRepository;
import com.messmate.repository.LeaveRequestRepository;
import com.messmate.repository.OwnerRepository;
import com.messmate.repository.PaymentRepository;
import com.messmate.service.OwnerService;

import jakarta.servlet.http.HttpSession;

@Controller
public class AuthController {

    @Autowired private CustomerMessDetailsRepository customerMessRepository;
    @Autowired private AttendanceRepository          attendanceRepository;
    @Autowired private PaymentRepository             paymentRepository;
    @Autowired private LeaveRequestRepository        leaveRequestRepository;
    @Autowired private OwnerRepository               ownerRepository;
    @Autowired private OwnerService                  ownerService;

    // ── Home / Landing ─────────────────────────────
    @GetMapping("/")
    public String index(Model model) {
        addPlatformStats(model);
        return "auth/index";
    }

    @GetMapping("/home")
    public String home(Model model) {
        addPlatformStats(model);
        return "auth/home";
    }

    // Real, live counts for the public landing page stat cards —
    // always queried fresh from the database, never hardcoded/cached.
    private void addPlatformStats(Model model) {
        long totalOwners        = ownerRepository.count();
        long totalCustomers     = customerMessRepository.count();
        long totalBillsGenerated = paymentRepository.count();

        model.addAttribute("totalOwners",         totalOwners);
        model.addAttribute("totalCustomers",      totalCustomers);
        model.addAttribute("totalBillsGenerated", totalBillsGenerated);
    }

    // ── Owner auth pages ───────────────────────────
    @GetMapping("/owner/login")
    public String ownerLogin() { return "owner/owner-login"; }

    @GetMapping("/owner/register")
    public String ownerRegister() { return "owner/owner-register"; }

    // ── Owner Registration Save ─────────────────────
    @PostMapping("/owner/save")
    public String saveOwner(@ModelAttribute Owner owner, Model model) {

        if (ownerService.existsByEmail(owner.getEmail())) {
            model.addAttribute("error", "Email already registered. Please login.");
            return "owner/owner-register";
        }

        ownerService.saveOwner(owner);
        model.addAttribute("successPopup", true);
        return "owner/owner-register";
    }

    // ── Owner Dashboard (GET — after login redirect) ─
    @GetMapping("/owner/dashboard")
    public String ownerDashboard(HttpSession session, Model model) {

        String messName  = (String) session.getAttribute("messName");
        String ownerName = (String) session.getAttribute("ownerName");

        if (messName == null) return "redirect:/owner/login";

        long   totalCustomers    = customerMessRepository.findByMessName(messName).size();
        Long   totalAttendance   = attendanceRepository.countAttendanceByMess(messName);
        Double monthlyCollection = paymentRepository.getTotalCollection(messName);
        String billMonth         = java.time.YearMonth.now().toString();
        Long   pendingPaymentsCount = paymentRepository.getPendingPaymentsCount(messName, billMonth);
        long   pendingLeaves     = leaveRequestRepository
                .findByMessNameAndStatus(messName, "PENDING").size();

        model.addAttribute("ownerName",         ownerName);
        model.addAttribute("messName",           messName);
        model.addAttribute("totalCustomers",     totalCustomers);
        model.addAttribute("todayAttendance",    totalAttendance   != null ? totalAttendance   : 0L);
        model.addAttribute("pendingPayments",    pendingPaymentsCount != null ? pendingPaymentsCount : 0L);
        model.addAttribute("monthlyCollection",  monthlyCollection != null ? monthlyCollection : 0.0);
        model.addAttribute("pendingLeaves",      pendingLeaves);

        return "owner/dashboard";
    }

    // ── Portal helper ───────────────────────────────
    @GetMapping("/owner")
    public String ownerPortal() { return "owner/owner"; }

    @GetMapping("/customer")
    public String customerPortal() { return "customer/customer"; }

    // ── Logout ─────────────────────────────────────
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}
