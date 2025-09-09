package com.poc.table.modifier.service;

import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
//import com.itextpdf.layout.property.TextAlignment;
import com.itextpdf.layout.properties.VerticalAlignment;

import com.itextpdf.layout.properties.TextAlignment;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.stereotype.Service;
import technology.tabula.ObjectExtractor;
import technology.tabula.Page;
import technology.tabula.RectangularTextContainer;
import technology.tabula.extractors.SpreadsheetExtractionAlgorithm;

import java.awt.geom.Rectangle2D;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PdfTableModifier {

    // 1. Extract all tables from PDF
    public List<technology.tabula.Table> extractTables(File pdfFile) throws Exception {
        List<technology.tabula.Table> result = new ArrayList<>();

        try (PDDocument document = PDDocument.load(pdfFile)) {
            ObjectExtractor extractor = new ObjectExtractor(document);
            SpreadsheetExtractionAlgorithm sea = new SpreadsheetExtractionAlgorithm();

            for (int pageNum = 1; pageNum <= document.getNumberOfPages(); pageNum++) {
                Page page = extractor.extract(pageNum);
                List<? extends technology.tabula.Table> tables = sea.extract(page);
                result.addAll(tables);
            }
        }
        return result;
    }

    // 2. Find Table 3 by header check
    public technology.tabula.Table findTable3(List<technology.tabula.Table> tables) {
        for (technology.tabula.Table t : tables) {
            if (!t.getRows().isEmpty()) {
                List<String> header = t.getRows().get(0).stream()
                        .map(c -> c.getText().trim())
                        .collect(Collectors.toList());
                if (!header.isEmpty() && header.get(0).startsWith("3")) {
                    return t;
                }
            }
        }
        return null;
    }

    // 3. Clone and modify table values
    public List<List<String>> cloneAndModify(technology.tabula.Table table) {
        List<List<String>> newData = new ArrayList<>();
        for (int r = 0; r < table.getRows().size(); r++) {
            List<RectangularTextContainer> row = table.getRows().get(r);
            List<String> rowText = row.stream()
                    .map(c -> c.getText().trim())
                    .collect(Collectors.toList());

            // Example modification: change 2nd column of 2nd row
            if (r == 1 && rowText.size() > 1) {
                rowText.set(1, "NEW VALUE");
            }

            newData.add(rowText);
        }
        return newData;
    }

    // 4. Insert new table just below the original one
    public void insertTableBelow(File pdfFile, File outFile,
                                 technology.tabula.Table originalTable,
                                 List<List<String>> newTableData,
                                 int pageNum) throws Exception {

        PdfDocument pdfDoc = new PdfDocument(new PdfReader(pdfFile), new PdfWriter(outFile));
        Document doc = new Document(pdfDoc);

        // Find bottom Y of the original table
        double minY = Double.MAX_VALUE;
        for (List<RectangularTextContainer> row : originalTable.getRows()) {
            for (RectangularTextContainer cell : row) {
                Rectangle2D bbox = cell.getBounds();
                if (bbox != null) {
                    minY = Math.min(minY, bbox.getY()); // Tabula uses top-left origin
                }
            }
        }

        PdfPage page = pdfDoc.getPage(pageNum);
        Rectangle pageSize = page.getPageSize();

        // Convert Tabula Y (top-left) to iText Y (bottom-left)
        float bottomY = (float) (pageSize.getHeight() - minY);
        float x = pageSize.getLeft() + 50;
        float y = bottomY - 50; // add some gap
        float width = pageSize.getWidth() - 100;

        // Build iText table
        Table itextTable = new Table(newTableData.get(0).size());
        for (List<String> row : newTableData) {
            for (String cell : row) {
                itextTable.addCell(cell);
            }
        }

        // Add a label before new table
        doc.showTextAligned(new Paragraph("Modified Table 3:"),
                x, y + 40,
                pageNum, TextAlignment.LEFT, VerticalAlignment.BOTTOM, 0);

        itextTable.setFixedPosition(pageNum, x, y, width);
        doc.add(itextTable);

        doc.close();
        pdfDoc.close();
    }
}