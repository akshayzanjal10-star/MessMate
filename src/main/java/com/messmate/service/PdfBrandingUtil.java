package com.messmate.service;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;

/**
 * Shared helper for generating a modern, professional, branded look
 * across every PDF produced by MessMate (bills, receipts, final settlements).
 */
public final class PdfBrandingUtil {

    public static final BaseColor BRAND_ORANGE = new BaseColor(255, 102, 0);
    public static final BaseColor BRAND_DARK   = new BaseColor(36, 36, 62);
    public static final BaseColor BRAND_GREEN  = new BaseColor(40, 167, 69);
    public static final BaseColor LIGHT_GREY   = new BaseColor(247, 247, 250);
    public static final BaseColor MID_GREY     = new BaseColor(110, 110, 120);

    private PdfBrandingUtil() {}

    /** Draws a colored letterhead banner across the top of the page and returns the cursor Y position below it. */
    public static void drawHeaderBanner(PdfWriter writer, Document doc, String messName, String docTitle) throws DocumentException {
        PdfContentByte canvas = writer.getDirectContent();
        float pageWidth  = doc.getPageSize().getWidth();
        float bannerTop  = doc.getPageSize().getHeight();
        float bannerHeight = 95f;

        // Banner background
        canvas.saveState();
        canvas.setColorFill(BRAND_DARK);
        canvas.rectangle(0, bannerTop - bannerHeight, pageWidth, bannerHeight);
        canvas.fill();
        // Accent stripe
        canvas.setColorFill(BRAND_ORANGE);
        canvas.rectangle(0, bannerTop - bannerHeight, pageWidth, 6f);
        canvas.fill();
        canvas.restoreState();

        Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, BaseColor.WHITE);
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA, 13, new BaseColor(255, 200, 160));
        Font subFont   = FontFactory.getFont(FontFactory.HELVETICA, 10, BaseColor.LIGHT_GRAY);

        ColumnText.showTextAligned(canvas, Element.ALIGN_LEFT,
                new Phrase("🍽  MessMate", brandFont), 50, bannerTop - 38, 0);
        ColumnText.showTextAligned(canvas, Element.ALIGN_LEFT,
                new Phrase(docTitle, titleFont), 50, bannerTop - 58, 0);
        if (messName != null && !messName.isEmpty()) {
            ColumnText.showTextAligned(canvas, Element.ALIGN_RIGHT,
                    new Phrase(messName, brandFont), pageWidth - 50, bannerTop - 38, 0);
            ColumnText.showTextAligned(canvas, Element.ALIGN_RIGHT,
                    new Phrase("Mess Management System", subFont), pageWidth - 50, bannerTop - 58, 0);
        }

        doc.add(new Paragraph(" "));
        doc.add(new Paragraph(" "));
        Paragraph spacer = new Paragraph(" ");
        spacer.setSpacingAfter(35f);
        doc.add(spacer);
    }

    /** Standard 2-column info table with a branded header band. */
    public static PdfPTable infoTable() {
        PdfPTable table = new PdfPTable(2);
        try {
            table.setWidthPercentage(100);
            table.setWidths(new float[]{1.4f, 2.6f});
        } catch (DocumentException ignored) {}
        table.setSpacingBefore(6f);
        table.setSpacingAfter(14f);
        return table;
    }

    public static void addRow(PdfPTable table, String label, String value) {
        Font lf = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, BRAND_DARK);
        Font vf = FontFactory.getFont(FontFactory.HELVETICA, 10.5f, BaseColor.BLACK);

        PdfPCell c1 = new PdfPCell(new Phrase(label, lf));
        c1.setPadding(9);
        c1.setBackgroundColor(LIGHT_GREY);
        c1.setBorderColor(new BaseColor(225, 225, 230));
        table.addCell(c1);

        PdfPCell c2 = new PdfPCell(new Phrase(value != null ? value : "-", vf));
        c2.setPadding(9);
        c2.setBorderColor(new BaseColor(225, 225, 230));
        table.addCell(c2);
    }

    /** Highlighted total/amount box. */
    public static PdfPTable amountBox(String label, String amountText, BaseColor accent) {
        PdfPTable wrap = new PdfPTable(1);
        try { wrap.setWidthPercentage(100); } catch (Exception ignored) {}
        wrap.setSpacingBefore(6f);
        wrap.setSpacingAfter(18f);

        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(new BaseColor(accent.getRed(), accent.getGreen(), accent.getBlue(), 30));
        cell.setBorder(Rectangle.BOX);
        cell.setBorderColor(accent);
        cell.setBorderWidth(1.2f);
        cell.setPadding(16);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);

        Font labelFont  = FontFactory.getFont(FontFactory.HELVETICA, 10, MID_GREY);
        Font amountFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 24, accent);

        Paragraph labelP = new Paragraph(label.toUpperCase(), labelFont);
        labelP.setAlignment(Element.ALIGN_CENTER);
        Paragraph amtP = new Paragraph(amountText, amountFont);
        amtP.setAlignment(Element.ALIGN_CENTER);
        amtP.setSpacingBefore(4f);

        cell.addElement(labelP);
        cell.addElement(amtP);
        wrap.addCell(cell);
        return wrap;
    }

    /** Footer note + thin divider. */
    public static void addFooter(Document doc, String note) throws DocumentException {
        Paragraph divider = new Paragraph("────────────────────────────────────────────");
        divider.setAlignment(Element.ALIGN_CENTER);
        Font dividerFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new BaseColor(210, 210, 215));
        divider.getFont().setColor(new BaseColor(210, 210, 215));
        divider.setFont(dividerFont);
        divider.setSpacingBefore(8f);
        doc.add(divider);

        Font footFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 10, MID_GREY);
        Paragraph foot = new Paragraph(note, footFont);
        foot.setAlignment(Element.ALIGN_CENTER);
        foot.setSpacingBefore(8f);
        doc.add(foot);

        Font brandFoot = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, BRAND_ORANGE);
        Paragraph brand = new Paragraph("Powered by MessMate — Smart Mess Management", brandFoot);
        brand.setAlignment(Element.ALIGN_CENTER);
        brand.setSpacingBefore(4f);
        doc.add(brand);
    }
}
