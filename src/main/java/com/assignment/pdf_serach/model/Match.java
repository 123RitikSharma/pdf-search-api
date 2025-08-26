package com.assignment.pdf_serach.model;

public record Match(
        int page,          // 1-based page index
        String snippet,
        int startIndex,    // start index in that page's text (normalized space newlines)
        int endIndex,
        double score
) {
    public Match withScore(double s) {
        return new Match(page, snippet, startIndex, endIndex, s);
    }
}

