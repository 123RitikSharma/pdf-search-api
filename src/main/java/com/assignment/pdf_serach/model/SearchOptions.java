package com.assignment.pdf_serach.model;

public record SearchOptions(
        boolean caseSensitive,
        int maxSnippets,
        int contextChars,
        boolean useSemantic
) {
    public static SearchOptions defaults() {
        return new SearchOptions(false, 5, 120, false);
    }
}

