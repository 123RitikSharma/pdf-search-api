package com.assignment.pdf_serach.model;

import java.util.List;

public record SearchResponse(
        String query,
        int totalMatches,
        List<Match> matches
) { }

