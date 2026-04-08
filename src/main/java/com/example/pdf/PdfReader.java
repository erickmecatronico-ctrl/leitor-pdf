package com.example.pdf;

import java.io.File;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

public class PdfReader {

public static String read(String pdfPath) throws Exception {
    StringBuilder sb = new StringBuilder();

    try (PDDocument document = PDDocument.load(new File(pdfPath))) {
        PDFTextStripper stripper = new PDFTextStripper();

        for (int i = 1; i <= document.getNumberOfPages(); i++) {
            stripper.setStartPage(i);
            stripper.setEndPage(i);
            sb.append("\n===== PAGE ").append(i).append(" =====\n");
            sb.append(stripper.getText(document));
        }
    }
    return sb.toString();
}

}
