package com.messmate.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.messmate.entity.Attendance;
import com.messmate.entity.BillAdjustment;
import com.messmate.entity.CustomerMessDetails;
import com.messmate.entity.OwnerScanner;
import com.messmate.repository.AttendanceRepository;
import com.messmate.repository.BillAdjustmentRepository;
import com.messmate.repository.CustomerMessDetailsRepository;
import com.messmate.repository.OwnerScannerRepository;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;

@Controller
public class BillController {

    @Autowired private AttendanceRepository          attendanceRepository;
    @Autowired private CustomerMessDetailsRepository customerMessRepository;
    @Autowired private OwnerScannerRepository        ownerScannerRepository;
    @Autowired private BillAdjustmentRepository      billAdjustmentRepository;

    // Public base URL of the deployed app (e.g. https://messmate.up.railway.app).
    // Set the APP_BASE_URL environment variable when deploying; defaults to
    // localhost for local development.
    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    // Agar owner ne is customer + month ke liye bill manually edit karke save
    // kiya hai, to woh saved values laata hai; warna null return karta hai.
    private BillAdjustment findAdjustment(String messName, String customerName, String billMonth) {
        return billAdjustmentRepository
                .findByCustomerNameAndMessNameAndBillMonth(customerName, messName, billMonth)
                .orElse(null);
    }

    // Owner generates bill for a specific customer
    @GetMapping("/owner/generate-bill")
    public String generateBill(
            @RequestParam(value = "customerName", required = false) String customerName,
            HttpSession session, Model model) {

        String messName = (String) session.getAttribute("messName");
        if (messName == null) return "redirect:/owner/login";

        // If no customerName param, try lastCustomerName from session
        if (customerName == null || customerName.isEmpty()) {
            customerName = (String) session.getAttribute("lastCustomerName");
        }
        if (customerName == null || customerName.isEmpty()) {
            return "redirect:/owner/attendance";
        }

        // Save for later use
        session.setAttribute("lastCustomerName", customerName);

        List<Attendance> list = attendanceRepository.findByCustomerName(customerName);

        int totalLunch = 0, totalDinner = 0, totalAtt = 0;
        double totalAmount = 0;

        for (Attendance att : list) {
            totalLunch  += att.getLunchCount()     == null ? 0 : att.getLunchCount();
            totalDinner += att.getDinnerCount()    == null ? 0 : att.getDinnerCount();
            totalAtt    += att.getTotalAttendance()== null ? 0 : att.getTotalAttendance();
            totalAmount += att.getAmount()         == null ? 0 : att.getAmount();
        }

        // Phone from CustomerMessDetails
        CustomerMessDetails cmd = customerMessRepository.findByFullName(customerName).orElse(null);
        String customerPhone = cmd != null ? cmd.getPhone() : "";
        String customerEmail = cmd != null ? cmd.getEmail() : "";

        // UPI from OwnerScanner
        OwnerScanner scanner = ownerScannerRepository.findByMessName(messName).orElse(null);
        String upiId    = scanner != null ? scanner.getUpiId() : "";
        String qrImage  = scanner != null ? scanner.getQrImage() : "";

        String billMonth = java.time.YearMonth.now().toString();

        // Agar owner ne is customer + is month ka bill pehle edit karke save
        // kiya hai, to auto-calculated totals ke bajaye woh saved values dikhao.
        BillAdjustment adjustment = findAdjustment(messName, customerName, billMonth);
        boolean isEdited = adjustment != null;
        if (isEdited) {
            totalLunch   = adjustment.getLunchCount()      != null ? adjustment.getLunchCount()      : totalLunch;
            totalDinner  = adjustment.getDinnerCount()     != null ? adjustment.getDinnerCount()     : totalDinner;
            totalAtt     = adjustment.getTotalAttendance() != null ? adjustment.getTotalAttendance() : totalAtt;
            totalAmount  = adjustment.getAmount()          != null ? adjustment.getAmount()          : totalAmount;
        }

        model.addAttribute("customerName",    customerName);
        model.addAttribute("messName",        messName);
        model.addAttribute("customerPhone",   customerPhone);
        model.addAttribute("customerEmail",   customerEmail);
        model.addAttribute("totalLunch",      totalLunch);
        model.addAttribute("totalDinner",     totalDinner);
        model.addAttribute("totalAttendance", totalAtt);
        model.addAttribute("totalAmount",     totalAmount);
        model.addAttribute("upiId",           upiId);
        model.addAttribute("qrImage",         qrImage);
        model.addAttribute("billMonth",       billMonth);
        model.addAttribute("isEdited",        isEdited);
        model.addAttribute("paymentLink",     baseUrl + "/customer/payment");

        return "owner/bill";
    }

    // Owner "Save Bill" dabata hai to edited lunch/dinner/attendance/amount
    // yaha se save hote hain — is customer + is month ke liye. Agli baar bill
    // generate hote waqt yehi saved values dikhengi, jab tak dobara edit na ho.
    @PostMapping("/owner/save-bill-edit")
    @ResponseBody
    public String saveBillEdit(
            @RequestParam("customerName") String customerName,
            @RequestParam("messName")     String messName,
            @RequestParam("billMonth")    String billMonth,
            @RequestParam("lunch")        Integer lunch,
            @RequestParam("dinner")       Integer dinner,
            @RequestParam("attendance")   Integer attendance,
            @RequestParam("amount")       Double amount) {

        BillAdjustment adjustment = billAdjustmentRepository
                .findByCustomerNameAndMessNameAndBillMonth(customerName, messName, billMonth)
                .orElse(new BillAdjustment());

        adjustment.setCustomerName(customerName);
        adjustment.setMessName(messName);
        adjustment.setBillMonth(billMonth);
        adjustment.setLunchCount(lunch);
        adjustment.setDinnerCount(dinner);
        adjustment.setTotalAttendance(attendance);
        adjustment.setAmount(amount);
        adjustment.setUpdatedAt(java.time.LocalDateTime.now());

        billAdjustmentRepository.save(adjustment);
        return "OK";
    }

    // Download PDF bill
    @GetMapping("/owner/download-bill")
    public void downloadBill(
            @RequestParam(value = "customerName", required = false) String customerName,
            HttpSession session, HttpServletResponse response) throws Exception {

        String messName = (String) session.getAttribute("messName");
        if (customerName == null || customerName.isEmpty()) {
            customerName = (String) session.getAttribute("lastCustomerName");
        }
        if (customerName == null) return;

        List<Attendance> list = attendanceRepository.findByCustomerName(customerName);

        int totalLunch = 0, totalDinner = 0, totalAtt = 0;
        double totalAmount = 0;
        for (Attendance att : list) {
            totalLunch  += att.getLunchCount()     == null ? 0 : att.getLunchCount();
            totalDinner += att.getDinnerCount()    == null ? 0 : att.getDinnerCount();
            totalAtt    += att.getTotalAttendance()== null ? 0 : att.getTotalAttendance();
            totalAmount += att.getAmount()         == null ? 0 : att.getAmount();
        }

        CustomerMessDetails cmd = customerMessRepository.findByFullName(customerName).orElse(null);
        String phone = cmd != null ? cmd.getPhone() : "";

        // Same month-wise saved edit override jo bill view page me use hota hai
        String billMonth = java.time.YearMonth.now().toString();
        BillAdjustment adjustment = findAdjustment(messName, customerName, billMonth);
        if (adjustment != null) {
            if (adjustment.getLunchCount()      != null) totalLunch   = adjustment.getLunchCount();
            if (adjustment.getDinnerCount()     != null) totalDinner  = adjustment.getDinnerCount();
            if (adjustment.getTotalAttendance() != null) totalAtt     = adjustment.getTotalAttendance();
            if (adjustment.getAmount()          != null) totalAmount  = adjustment.getAmount();
        }

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition",
                "attachment; filename=MessBill_" + customerName.replace(" ","_") + ".pdf");

        Document doc = new Document(PageSize.A4, 50, 50, 50, 50);
        PdfWriter writer = PdfWriter.getInstance(doc, response.getOutputStream());
        doc.open();

        com.messmate.service.PdfBrandingUtil.drawHeaderBanner(writer, doc, messName, "Monthly Mess Bill Statement");

        PdfPTable table = com.messmate.service.PdfBrandingUtil.infoTable();
        com.messmate.service.PdfBrandingUtil.addRow(table, "Customer Name",    customerName);
        com.messmate.service.PdfBrandingUtil.addRow(table, "Mess Name",       messName != null ? messName : "");
        com.messmate.service.PdfBrandingUtil.addRow(table, "Phone",           phone);
        com.messmate.service.PdfBrandingUtil.addRow(table, "Total Lunch",     String.valueOf(totalLunch));
        com.messmate.service.PdfBrandingUtil.addRow(table, "Total Dinner",    String.valueOf(totalDinner));
        com.messmate.service.PdfBrandingUtil.addRow(table, "Total Attendance",String.valueOf(totalAtt));
        doc.add(table);

        doc.add(com.messmate.service.PdfBrandingUtil.amountBox(
                "Total Bill Amount", "₹ " + String.format("%.0f", totalAmount),
                com.messmate.service.PdfBrandingUtil.BRAND_GREEN));

        com.messmate.service.PdfBrandingUtil.addFooter(doc, "Thank you for using MessMate! Please pay before end of month.");
        doc.close();
    }
}
