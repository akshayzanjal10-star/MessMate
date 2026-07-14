package com.messmate.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.messmate.entity.Attendance;
import com.messmate.entity.Customer;
import com.messmate.entity.CustomerMessDetails;
import com.messmate.entity.LeaveRequest;
import com.messmate.entity.Payment;
import com.messmate.repository.AttendanceRepository;
import com.messmate.repository.CustomerMessDetailsRepository;
import com.messmate.repository.CustomerRepository;
import com.messmate.repository.LeaveRequestRepository;
import com.messmate.repository.MessDetailsRepository;
import com.messmate.repository.PaymentRepository;
import com.messmate.service.CustomerService;

import jakarta.servlet.http.HttpSession;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

@Controller
public class CustomerController {

    @Autowired private CustomerService customerService;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private CustomerMessDetailsRepository customerMessRepository;
    @Autowired private MessDetailsRepository messDetailsRepository;
    @Autowired private AttendanceRepository attendanceRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private LeaveRequestRepository leaveRequestRepository;

    @GetMapping("/customer/register")
    public String customerRegister() { return "customer/customer-register"; }

    @PostMapping("/customer/save")
    public String saveCustomer(@ModelAttribute Customer customer, Model model) {
        if (customerService.existsByEmail(customer.getEmail())) {
            model.addAttribute("error", "Already registered. Please Login.");
            return "customer/customer-register";
        }
        customerService.save(customer);
        model.addAttribute("successPopup", true);
        return "customer/customer-register";
    }

    @GetMapping("/customer/login")
    public String customerLogin() { return "customer/customer-login"; }

    @PostMapping("/customer/login")
    public String processLogin(
            @RequestParam String email,
            @RequestParam String password,
            HttpSession session, Model model) {

        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer != null && customer.getPassword().equals(password)) {
            session.setAttribute("customerId",   customer.getId());
            session.setAttribute("customerName", customer.getFullName());

            // If they arrived here via a payment link (e.g. from WhatsApp),
            // send them straight back to it instead of the generic dashboard.
            Object redirectTo = session.getAttribute("postLoginRedirect");
            if (redirectTo != null) {
                session.removeAttribute("postLoginRedirect");
                return "redirect:" + redirectTo;
            }
            return "redirect:/customer/dashboard";
        }
        model.addAttribute("error", "Invalid Email or Password");
        return "customer/customer-login";
    }

    @GetMapping("/customer/dashboard")
    public String customerDashboard(HttpSession session, Model model) {

        String customerName = (String) session.getAttribute("customerName");
        if (customerName == null) return "redirect:/customer/login";

        model.addAttribute("customerName", customerName);

        // Mess details from CustomerMessDetails
        CustomerMessDetails cmd = customerMessRepository.findByFullName(customerName).orElse(null);
        String messName = "";
        if (cmd != null) {
            messName = cmd.getMessName();
            model.addAttribute("messName",   messName);
            model.addAttribute("foodType",   cmd.getFoodType());
            model.addAttribute("tiffinTime", cmd.getTiffinTime());
            model.addAttribute("joinDate",   cmd.getJoinDate());
        }

        // Current month bill
        String currentMonth = LocalDate.now()
                .getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH).toUpperCase();
        List<Attendance> attList = attendanceRepository
                .findByCustomerNameAndMonthName(customerName, currentMonth);
        double monthlyBill = attList.stream()
                .mapToDouble(a -> a.getAmount() == null ? 0 : a.getAmount()).sum();

        // Payment status this month
        String billMonth = YearMonth.now().toString();
        Payment existingPayment = paymentRepository
                .findByCustomerNameAndBillMonth(customerName, billMonth).orElse(null);

        String paymentStatus;
        String paymentMode = existingPayment != null ? existingPayment.getPaymentMode() : null;
        if (existingPayment != null && "PAID".equals(existingPayment.getPaymentStatus())) {
            // Any recorded payment (ONLINE or CASH) means the bill is settled -> PAID
            paymentStatus = "PAID";
        } else if (existingPayment != null && Boolean.TRUE.equals(existingPayment.getBillSent())) {
            // Owner has sent the bill but it isn't paid yet
            paymentStatus = LocalDate.now().getDayOfMonth() >= 25 ? "UNPAID" : "PENDING";
        } else {
            // No bill has been sent to the customer yet — must NOT show as Pending
            paymentStatus = "NOT_SENT";
        }

        // Summary counts
        long totalCustomers = customerRepository.findAll().size();
        long totalMess      = messDetailsRepository.findAll().size();

        model.addAttribute("totalCustomers",  totalCustomers);
        model.addAttribute("totalMess",       totalMess);
        model.addAttribute("monthlyBill",     monthlyBill);
        model.addAttribute("paymentStatus",   paymentStatus);
        model.addAttribute("paymentMode",     paymentMode);
        model.addAttribute("currentMonth",    currentMonth);

        // Leave status - always reflects the latest live state, no manual refresh needed
        LeaveRequest pendingOrAccepted = leaveRequestRepository
                .findByCustomerNameAndStatus(customerName, "PENDING").orElse(null);
        if (pendingOrAccepted == null) {
            pendingOrAccepted = leaveRequestRepository
                    .findByCustomerNameAndStatus(customerName, "ACCEPTED").orElse(null);
        }
        model.addAttribute("activeLeaveRequest", pendingOrAccepted);

        return "customer/customer-dashboard";
    }

    @GetMapping("/customer/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/customer/login";
    }
}
