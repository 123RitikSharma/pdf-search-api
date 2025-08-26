package com.assignment.pdf_serach.service;

import com.assignment.pdf_serach.exception.PdfProcessingException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Service
public class PdfTextExtractor {

    public List<String> extractPages(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new PdfProcessingException("PDF file is empty.");
        }
        if (!"application/pdf".equalsIgnoreCase(file.getContentType())
                && (file.getOriginalFilename() == null || !file.getOriginalFilename().toLowerCase().endsWith(".pdf"))) {
            throw new PdfProcessingException("Only PDF files are supported.");
        }

        try (InputStream in = file.getInputStream(); PDDocument doc = PDDocument.load(in)) {
            if (doc.isEncrypted()) {
                throw new PdfProcessingException("PDF is encrypted and cannot be processed.");
            }

            int totalPages = doc.getNumberOfPages();
            PDFTextStripper stripper = new PDFTextStripper();
            List<String> pages = new ArrayList<>(Math.max(totalPages, 1));

            for (int i = 1; i <= totalPages; i++) {
                stripper.setStartPage(i);
                stripper.setEndPage(i);
                String text = stripper.getText(doc);
                // Normalize line breaks to spaces; keep original indices predictable
                text = text.replace("\r", " ").replace("\n", " ");
                pages.add(text);
            }
            return pages;
        } catch (IOException e) {
            throw new PdfProcessingException("Failed to read PDF: " + e.getMessage(), e);
        }
    }
}

