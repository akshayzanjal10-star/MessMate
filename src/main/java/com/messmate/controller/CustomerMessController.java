package com.messmate.controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.messmate.entity.CustomerMessDetails;
import com.messmate.entity.MessDetails;
import com.messmate.repository.CustomerMessDetailsRepository;
import com.messmate.repository.MessDetailsRepository;

import jakarta.servlet.http.HttpSession;

@Controller
public class CustomerMessController {

    @Autowired private MessDetailsRepository            messDetailsRepository;
    @Autowired private CustomerMessDetailsRepository    customerMessRepository;

    // Show All Available Messes to Join
    @GetMapping("/customer/mess-list")
    public String messList(Model model) {
        model.addAttribute("messList", messDetailsRepository.findAll());
        return "customer/mess-list";
    }

    // Show Join Form pre-filled with mess name
    @GetMapping("/customer/join/{id}")
    public String joinMess(@PathVariable Long id, HttpSession session, Model model) {

        MessDetails mess = messDetailsRepository.findById(id).orElse(null);
        CustomerMessDetails customer = new CustomerMessDetails();

        if (mess != null) {
            customer.setMessName(mess.getMessName());
        }
        customer.setJoinDate(LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));

        // Pre-fill from session if logged in
        String customerName = (String) session.getAttribute("customerName");
        if (customerName != null) {
            customer.setFullName(customerName);
        }

        model.addAttribute("customer", customer);
        return "customer/customer-details";
    }

    // Save Customer Mess Details
    @PostMapping("/customer/details/save")
    public String saveCustomerDetails(
            @ModelAttribute CustomerMessDetails customer,
            HttpSession session,
            Model model) {

        customerMessRepository.save(customer);
        model.addAttribute("successMessage", "Successfully Joined the Mess!");
        return "customer/customer-details-success";
    }

    // My Mess Details — show only THIS customer's record
    @GetMapping("/customer/my-mess")
    public String myMessDetails(HttpSession session, Model model) {

        String customerName = (String) session.getAttribute("customerName");
        if (customerName == null) return "redirect:/customer/login";

        List<CustomerMessDetails> customerList = customerMessRepository.findAll()
                .stream()
                .filter(c -> customerName.equals(c.getFullName()))
                .collect(java.util.stream.Collectors.toList());

        model.addAttribute("customerList", customerList);
        return "customer/customer-my-mess";
    }

    // Ownership check: a customer may only edit/delete their own mess-details
    // record — matched against the logged-in session's customerName, exactly
    // like the owner-side isOwnedByCurrentSession check for MessDetails.
    private boolean isOwnedByCurrentCustomer(CustomerMessDetails cmd, HttpSession session) {
        if (cmd == null) return false;
        String sessionCustomerName = (String) session.getAttribute("customerName");
        return sessionCustomerName != null && sessionCustomerName.equals(cmd.getFullName());
    }

    @GetMapping("/customer/my-mess/edit/{id}")
    public String editMyMessDetails(@PathVariable Long id, HttpSession session, Model model) {
        String customerName = (String) session.getAttribute("customerName");
        if (customerName == null) return "redirect:/customer/login";

        CustomerMessDetails cmd = customerMessRepository.findById(id).orElse(null);
        if (!isOwnedByCurrentCustomer(cmd, session)) {
            return "redirect:/customer/my-mess";
        }
        model.addAttribute("customer", cmd);
        return "customer/edit-my-mess-details";
    }

    @PostMapping("/customer/my-mess/update")
    public String updateMyMessDetails(
            @ModelAttribute CustomerMessDetails customer,
            HttpSession session) {

        String customerName = (String) session.getAttribute("customerName");
        if (customerName == null) return "redirect:/customer/login";

        // Only allow updating a record that belongs to the logged-in customer
        CustomerMessDetails existing = customerMessRepository.findById(customer.getId()).orElse(null);
        if (!isOwnedByCurrentCustomer(existing, session)) {
            return "redirect:/customer/my-mess";
        }

        customerMessRepository.save(customer);

        return "redirect:/customer/my-mess?updated";
    }

    @GetMapping("/customer/my-mess/delete/{id}")
    public String deleteMyMessDetails(@PathVariable Long id, HttpSession session) {
        String customerName = (String) session.getAttribute("customerName");
        if (customerName == null) return "redirect:/customer/login";

        CustomerMessDetails cmd = customerMessRepository.findById(id).orElse(null);
        if (isOwnedByCurrentCustomer(cmd, session)) {
            customerMessRepository.deleteById(id);
        }
        return "redirect:/customer/my-mess?deleted";
    }

    // Owner: View all customers of their mess
    @GetMapping("/owner/customer-details")
    public String ownerCustomers(HttpSession session, Model model) {

        String messName = (String) session.getAttribute("messName");
        List<CustomerMessDetails> customerList = customerMessRepository.findByMessName(messName);
        model.addAttribute("customerList", customerList);
        return "owner/customer-details";
    }
}
