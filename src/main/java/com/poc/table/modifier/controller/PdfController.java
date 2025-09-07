package com.poc.table.modifier.controller;

import com.poc.table.modifier.dto.CellLocation;
import com.poc.table.modifier.service.TableModifierService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import technology.tabula.RectangularTextContainer;

import java.io.File;

@RestController
@RequestMapping("/pdf")
public class PdfController {

    @Autowired
    private TableModifierService tableModifierService;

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
        }catch (Exception e){
            tempFile.delete();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(("Error processing PDF : " + e.getMessage()).getBytes());
        }
    }
}