package com.assignment.pdf_serach.exception;

public class PdfProcessingException extends RuntimeException {
    public PdfProcessingException(String message) { super(message); }
    public PdfProcessingException(String message, Throwable cause) { super(message, cause); }
}

