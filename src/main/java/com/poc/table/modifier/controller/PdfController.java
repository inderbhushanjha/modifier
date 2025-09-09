package com.poc.table.modifier.controller;

import com.poc.table.modifier.dto.CellLocation;
import com.poc.table.modifier.service.PdfTableModifier;
import com.poc.table.modifier.service.TableModifierService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;

@RestController
@RequestMapping("/pdf")
public class PdfController {

    @Autowired
    private TableModifierService tableModifierService;

    @Autowired
    private PdfTableModifier service;

    @PatchMapping("/content")
    public ResponseEntity<byte[]> updatePdf(@RequestParam("file") MultipartFile file) throws Exception {
        File tempFile = File.createTempFile("upload", ".pdf");
        file.transferTo(tempFile);

        try {
            // Extract table cells and apply updates
            CellLocation cell = tableModifierService.findCellsToUpdate(
                    tempFile,
                    "RatePlanChange",
                    "ΠΑΛΑΙΟ ΠΡΟΓΡΑΜΜΑ",
                    "COSMOTE GIGAMAX 20GB"
            );

            byte[] updatedPdf = tableModifierService.updateCellsTagged(tempFile, cell, "AIRTEL GIPIGA 20GB");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDisposition(ContentDisposition.attachment().filename("updated.pdf").build());
            return ResponseEntity.ok().headers(headers).body(updatedPdf);
        } catch (Exception e) {
            tempFile.delete();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(("Error processing PDF : " + e.getMessage()).getBytes());
        }
    }


    @GetMapping("/tables")
    public ResponseEntity<?> listTables(@RequestParam("file") MultipartFile file) throws Exception {
        File input = File.createTempFile("upload", ".pdf");
        file.transferTo(input);


        File output = new File("C:/pacVerification_modified.pdf");

        PdfTableModifier service = new PdfTableModifier();

        List<technology.tabula.Table> tables = service.extractTables(input);
        technology.tabula.Table table3 = service.findTable3(tables);

        if (table3 != null) {
            List<List<String>> modified = service.cloneAndModify(table3);

            // Table 3 starts on page 4 in your PDF
            service.insertTableBelow(input, output, table3, modified, 4);
            return ResponseEntity.ok("✅ Modified table inserted into " + output.getAbsolutePath());
        } else {
            return ResponseEntity.ok("❌ Table 3 not found!");
        }


    }
}