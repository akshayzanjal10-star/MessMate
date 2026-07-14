package com.messmate.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.messmate.entity.MessDetails;
import com.messmate.entity.OwnerScanner;
import com.messmate.repository.MessDetailsRepository;
import com.messmate.repository.OwnerScannerRepository;

import jakarta.servlet.http.HttpSession;

@Controller
public class MessDetailsController {

    @Autowired private MessDetailsRepository messDetailsRepository;
    @Autowired private OwnerScannerRepository ownerScannerRepository;

    @GetMapping("/owner/mess-details")
    public String messDetails(Model model) {
        model.addAttribute("messDetails", new MessDetails());
        return "owner/mess-details";
    }

    @PostMapping("/owner/mess-details/save")
    public String saveMessDetails(
            @ModelAttribute MessDetails messDetails,
            HttpSession session) {

        messDetailsRepository.save(messDetails);
        session.setAttribute("messName", messDetails.getMessName());

        // After saving mess details, check if scanner already exists
        // If yes → go to dashboard, else → setup scanner
        OwnerScanner existing = ownerScannerRepository
                .findByMessName(messDetails.getMessName()).orElse(null);

        if (existing != null) {
            return "redirect:/owner/dashboard";
        }
        return "redirect:/owner/scanner";
    }

    // Gate on session "messName" — exactly like every other owner page
    // (Dashboard, Attendance, Payments, Monthly Status, etc.) — so this page
    // never kicks a logged-in owner back to login when the rest of the
    // dashboard works fine.
    @GetMapping("/owner/mess-owner-details")
    public String messOwnerDetails(HttpSession session, Model model) {
        String sessionMessName = (String) session.getAttribute("messName");
        if (sessionMessName == null || sessionMessName.isEmpty()) {
            return "redirect:/owner/login";
        }

        MessDetails mess = messDetailsRepository.findByMessName(sessionMessName).orElse(null);

        // Fallback for older sessions where messName might not match exactly
        if (mess == null) {
            String ownerEmail = (String) session.getAttribute("ownerEmail");
            if (ownerEmail != null) {
                mess = messDetailsRepository.findByEmail(ownerEmail);
            }
        }

        model.addAttribute("mess", mess);
        return "owner/mess-owner-details";
    }

    // Ownership check: match by session messName (the identifier the rest of
    // the app uses) OR by email, so a stale/mismatched email never wrongly
    // blocks an owner from managing their own mess.
    private boolean isOwnedByCurrentSession(MessDetails mess, HttpSession session) {
        if (mess == null) return false;
        String sessionMessName = (String) session.getAttribute("messName");
        String ownerEmail      = (String) session.getAttribute("ownerEmail");
        boolean messNameMatches = sessionMessName != null && !sessionMessName.isEmpty()
                && sessionMessName.equals(mess.getMessName());
        boolean emailMatches = ownerEmail != null && ownerEmail.equals(mess.getEmail());
        return messNameMatches || emailMatches;
    }

    @GetMapping("/owner/mess/delete/{id}")
    public String deleteMess(@PathVariable Long id, HttpSession session) {
        String sessionMessName = (String) session.getAttribute("messName");
        if (sessionMessName == null || sessionMessName.isEmpty()) return "redirect:/owner/login";

        MessDetails mess = messDetailsRepository.findById(id).orElse(null);
        if (isOwnedByCurrentSession(mess, session)) {
            messDetailsRepository.deleteById(id);
        }
        return "redirect:/owner/mess-owner-details";
    }

    @GetMapping("/owner/mess/edit/{id}")
    public String editMess(@PathVariable Long id, HttpSession session, Model model) {
        String sessionMessName = (String) session.getAttribute("messName");
        if (sessionMessName == null || sessionMessName.isEmpty()) return "redirect:/owner/login";

        MessDetails messDetails = messDetailsRepository.findById(id).orElse(null);
        if (!isOwnedByCurrentSession(messDetails, session)) {
            return "redirect:/owner/mess-owner-details";
        }
        model.addAttribute("messDetails", messDetails);
        return "owner/edit-mess-details";
    }

    @PostMapping("/owner/mess/update")
    public String updateMess(
            @ModelAttribute MessDetails messDetails,
            HttpSession session) {

        String sessionMessName = (String) session.getAttribute("messName");
        if (sessionMessName == null || sessionMessName.isEmpty()) return "redirect:/owner/login";

        // Only allow updating a mess record that belongs to the logged-in owner
        MessDetails existing = messDetailsRepository.findById(messDetails.getId()).orElse(null);
        if (!isOwnedByCurrentSession(existing, session)) {
            return "redirect:/owner/mess-owner-details";
        }

        messDetailsRepository.save(messDetails);
        session.setAttribute("messName", messDetails.getMessName());
        return "redirect:/owner/mess-owner-details";
    }
}
