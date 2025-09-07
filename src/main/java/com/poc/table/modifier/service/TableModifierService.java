package com.poc.table.modifier.service;

import com.itextpdf.kernel.pdf.*;
import com.itextpdf.kernel.pdf.*;
import com.poc.table.modifier.dto.CellLocation;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.stereotype.Service;
import technology.tabula.ObjectExtractor;
import technology.tabula.Page;
import technology.tabula.RectangularTextContainer;
import technology.tabula.Table;
import technology.tabula.extractors.SpreadsheetExtractionAlgorithm;

import java.io.File;
import java.text.Normalizer;
import java.util.*;
import java.util.stream.Collectors;




import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfName;
import com.itextpdf.kernel.pdf.PdfString;

import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.geom.Rectangle;

import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;

import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.kernel.pdf.tagging.StandardRoles;

import java.awt.geom.Rectangle2D;
import java.io.ByteArrayOutputStream;


@Service
public class TableModifierService {

    // === STEP 1: Extract target cells ===
    public CellLocation findCellsToUpdate(File pdfFile,
                                            String tableId,
                                            String targetHeader,
                                            String oldValue) throws Exception {

        try (PDDocument document = PDDocument.load(pdfFile)) {
            ObjectExtractor extractor = new ObjectExtractor(document);
            SpreadsheetExtractionAlgorithm sea = new SpreadsheetExtractionAlgorithm();

            for (int pageNum = 1; pageNum <= document.getNumberOfPages(); pageNum++) {
                Page page = extractor.extract(pageNum);
                List<? extends Table> tables = sea.extract(page);

                for (Table t : tables) {
                    List<List<RectangularTextContainer>> rows = t.getRows();
                    if (rows.isEmpty()) continue;

                    List<String> header = rows.get(0).stream()
                            .map(c -> normalizeCell(c.getText()))
                            .collect(Collectors.toList());

                    if (!classifyHeader(header).equals(tableId)) continue;

                    int colIdx = header.indexOf(targetHeader);
                    if (colIdx == -1) continue;

                    for (int r = 1; r < rows.size(); r++) {
                        List<RectangularTextContainer> row = rows.get(r);
                        if (colIdx >= row.size()) continue;

                        RectangularTextContainer cell = row.get(colIdx);
                        String cellText = normalizeCell(cell.getText());

                        if (cellText.equalsIgnoreCase(normalizeCell(oldValue))) {
                            return new CellLocation(pageNum, cell);
                        }
                    }
                }
            }
        }
        throw new Exception("couldn't find specified cell with data");
    }

    // === STEP 2: Render updated table with iText 7 ===
    public byte[] updateCellsTagged(File pdfFile, CellLocation location, String newData) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        PdfReader reader = new PdfReader(pdfFile);
        PdfWriter writer = new PdfWriter(out);
        PdfDocument pdfDoc = new PdfDocument(reader, writer);
        pdfDoc.setTagged();
        pdfDoc.getCatalog().setLang(new PdfString("en-US"));

        PdfPage page = pdfDoc.getPage(location.getPage());
        PdfCanvas canvas = new PdfCanvas(page);

        Rectangle2D bounds = location.getCell().getBounds();
        Rectangle rect = new Rectangle(
                (float) bounds.getX(),
                (float) (page.getPageSize().getTop() - bounds.getY() - bounds.getHeight()),
                (float) bounds.getWidth(),
                (float) bounds.getHeight()
        );

        // Erase old content visually and mark as artifact
        canvas.beginMarkedContentSequence(PdfName.Artifact);
        canvas.setFillColor(com.itextpdf.kernel.colors.ColorConstants.WHITE);
        canvas.rectangle(rect);
        canvas.fill();
        canvas.endMarkedContentSequence();

        // Add new tagged text
        Document doc = new Document(pdfDoc);
        Paragraph p = new Paragraph(newData)
                .setFont(PdfFontFactory.createFont(StandardFonts.HELVETICA, PdfEncodings.WINANSI, true))
                .setFontSize(8)
                .setFixedPosition(location.getPage(), rect.getLeft() + 2, rect.getBottom() + 2, rect.getWidth() - 4);
        p.getAccessibilityProperties().setRole(StandardRoles.TD);
        doc.add(p);

        doc.close();
        return out.toByteArray();
    }


    // === Utility Methods ===
    private String normalizeCell(String s) {
        return s == null ? "" : s.replace('\u00A0', ' ')
                .trim()
                .replaceAll("\\s+", " ");
    }

    private String signature(List<String> header) {
        String joined = header.stream().map(this::normalizeCell).collect(Collectors.joining("|"));
        String lower = joined.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
        return Normalizer.normalize(lower, Normalizer.Form.NFKC);
    }

    private String classifyHeader(List<String> header) {
        String h = signature(header);
        if (h.contains("αριθμος κινητου") && h.contains("προγραμμα") && h.contains("νεο")) {
            return "RatePlanChange";
        }
        if (h.contains("αριθμος κλησης") && h.contains("υπηρεσια")) {
            return "ServiceActivation";
        }
        return "GenericTable-" + Math.abs(h.hashCode());
    }
}