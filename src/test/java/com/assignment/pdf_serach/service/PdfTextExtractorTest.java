package com.assignment.pdf_serach.service;

import com.assignment.pdf_serach.exception.PdfProcessingException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PdfTextExtractorTest {

    private PdfTextExtractor extractor;

    @BeforeEach
    void setUp() {
        extractor = new PdfTextExtractor();
    }

    @Test
    void testNullFileThrowsException() {
        assertThrows(PdfProcessingException.class, () -> extractor.extractPages(null));
    }

    @Test
    void testEmptyFileThrowsException() {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(true);
        assertThrows(PdfProcessingException.class, () -> extractor.extractPages(file));
    }

    @Test
    void testNonPdfFileThrowsException() {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getContentType()).thenReturn("text/plain");
        when(file.getOriginalFilename()).thenReturn("not_a_pdf.txt");
        assertThrows(PdfProcessingException.class, () -> extractor.extractPages(file));
    }

    @Test
    void testValidPdfExtractsText() throws Exception {
        // Create in-memory PDF
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);

            try (PDPageContentStream contentStream = new PDPageContentStream(doc, page)) {
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA, 12);
                contentStream.newLineAtOffset(100, 700);
                contentStream.showText("Hello PDF World");
                contentStream.endText();
            }
            doc.save(out);
        }

        byte[] pdfBytes = out.toByteArray();
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getContentType()).thenReturn("application/pdf");
        when(file.getOriginalFilename()).thenReturn("test.pdf");
        when(file.getInputStream()).thenReturn(new ByteArrayInputStream(pdfBytes));

        List<String> pages = extractor.extractPages(file);

        assertNotNull(pages);
        assertEquals(1, pages.size());
        assertTrue(pages.get(0).contains("Hello PDF World"));
    }

    @Test
    void testIOExceptionThrowsPdfProcessingException() throws Exception {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getContentType()).thenReturn("application/pdf");
        when(file.getOriginalFilename()).thenReturn("test.pdf");
        when(file.getInputStream()).thenThrow(new java.io.IOException("boom"));

        assertThrows(PdfProcessingException.class, () -> extractor.extractPages(file));
    }
}

