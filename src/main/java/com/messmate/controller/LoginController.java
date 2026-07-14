package com.messmate.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.messmate.entity.Owner;
import com.messmate.entity.MessDetails;
import com.messmate.repository.OwnerRepository;
import com.messmate.repository.MessDetailsRepository;

import jakarta.servlet.http.HttpSession;

@Controller
public class LoginController {

    @Autowired private OwnerRepository       ownerRepository;
    @Autowired private MessDetailsRepository messDetailsRepository;

    @PostMapping("/owner/login-check")
    public String loginCheck(
            @RequestParam String email,
            @RequestParam String password,
            Model model,
            HttpSession session) {

        Owner owner = ownerRepository.findByEmail(email).orElse(null);

        if (owner == null || !owner.getPassword().equals(password)) {
            model.addAttribute("error", "Invalid Email Or Password");
            return "owner/owner-login";
        }

        // Store in session
        session.setAttribute("ownerName",  owner.getFullName());
        session.setAttribute("ownerEmail", email);

        // Find mess name for this owner's email
        MessDetails mess = messDetailsRepository.findByEmail(email);
        if (mess != null) {
            session.setAttribute("messName", mess.getMessName());
        } else {
            session.setAttribute("messName", "");
        }

        // Redirect to dashboard GET (which builds the model properly)
        return "redirect:/owner/dashboard";
    }
}
