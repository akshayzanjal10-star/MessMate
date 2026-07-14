package com.messmate.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.messmate.entity.Customer;
import com.messmate.repository.CustomerRepository;

import jakarta.servlet.http.HttpSession;

@Controller
public class CustomerLoginController {

    @Autowired
    private CustomerRepository customerRepository;

    // Legacy endpoint - forward to main login
    @PostMapping("/customer/login-check")
    public String loginCheck(
            @RequestParam String email,
            @RequestParam String password,
            HttpSession session,
            Model model) {

        Customer customer = customerRepository.findByEmail(email).orElse(null);

        if (customer == null || !customer.getPassword().equals(password)) {
            model.addAttribute("error", "Invalid Email Or Password");
            return "customer/customer-login";
        }

        session.setAttribute("customerId",   customer.getId());
        session.setAttribute("customerName", customer.getFullName());

        return "redirect:/customer/dashboard";
    }
}
