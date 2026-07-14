package com.messmate.controller;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;

import javax.imageio.ImageIO;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import com.messmate.entity.OwnerScanner;
import com.messmate.repository.OwnerScannerRepository;

import jakarta.servlet.http.HttpSession;

@Controller
public class OwnerScannerController {

    @Autowired
    private OwnerScannerRepository repository;

    @GetMapping("/owner/scanner")
    public String scannerPage(HttpSession session, Model model) {

        String messName = (String) session.getAttribute("messName");

        // If already have a scanner, load it
        if (messName != null) {
            OwnerScanner existing = repository.findByMessName(messName).orElse(null);
            if (existing != null) {
                model.addAttribute("scanner",   existing);
                model.addAttribute("qrImage",   existing.getQrImage());
                model.addAttribute("scannerId", existing.getId());
                return "owner/scanner";
            }
        }

        model.addAttribute("scanner", new OwnerScanner());
        return "owner/scanner";
    }

    @PostMapping("/owner/scanner/save")
    public String saveScanner(
            @ModelAttribute OwnerScanner scanner,
            Model model) {

        try {
            // UPI deep link — amount blank so customer enters it
            String qrText = "upi://pay?pa=" + scanner.getUpiId()
                    + "&pn=" + java.net.URLEncoder.encode(scanner.getMessName(), "UTF-8")
                    + "&cu=INR"
                    + "&tn=" + java.net.URLEncoder.encode("Mess Bill Payment", "UTF-8");

            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(qrText, BarcodeFormat.QR_CODE, 300, 300);

            BufferedImage image = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB);
            for (int x = 0; x < 300; x++) {
                for (int y = 0; y < 300; y++) {
                    image.setRGB(x, y, matrix.get(x, y) ? 0x000000 : 0xFFFFFF);
                }
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "png", baos);
            String qrBase64 = Base64.getEncoder().encodeToString(baos.toByteArray());

            // Upsert: if exists for same mess, update it
            OwnerScanner existing = repository.findByMessName(scanner.getMessName()).orElse(null);
            if (existing != null) {
                existing.setOwnerName(scanner.getOwnerName());
                existing.setPhone(scanner.getPhone());
                existing.setUpiId(scanner.getUpiId());
                existing.setQrImage(qrBase64);
                scanner = repository.save(existing);
            } else {
                scanner.setQrImage(qrBase64);
                scanner = repository.save(scanner);
            }

            model.addAttribute("success",   "QR Code Generated Successfully!");
            model.addAttribute("scannerId", scanner.getId());
            model.addAttribute("qrImage",   qrBase64);
            model.addAttribute("scanner",   scanner);

            return "owner/scanner";

        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("scanner", new OwnerScanner());
            model.addAttribute("error",   "QR generation failed: " + e.getMessage());
            return "owner/scanner";
        }
    }

    @GetMapping("/owner/scanner/download/{id}")
    public ResponseEntity<byte[]> downloadQR(@PathVariable Long id) {

        OwnerScanner scanner = repository.findById(id).orElseThrow();
        byte[] imageBytes = Base64.getDecoder().decode(scanner.getQrImage());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_PNG);
        headers.setContentDisposition(
                ContentDisposition.attachment().filename("MessMateQR.png").build());

        return ResponseEntity.ok().headers(headers).body(imageBytes);
    }

    @GetMapping("/owner/scanner/done")
    public String done() {
        return "redirect:/owner/dashboard";
    }
}
