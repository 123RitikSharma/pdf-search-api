package com.assignment.pdf_serach;

import com.assignment.pdf_serach.exception.BadRequestException;
import com.assignment.pdf_serach.model.SearchOptions;
import com.assignment.pdf_serach.model.SearchResponse;
import com.assignment.pdf_serach.service.PdfTextExtractor;
import com.assignment.pdf_serach.service.SearchService;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;

import java.util.List;

@RestController
@RequestMapping("/api")
@Validated
@RequiredArgsConstructor
public class SearchController {

    private final PdfTextExtractor extractor;
    private final SearchService searchService;

    @PostMapping(value = "/search/pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SearchResponse searchPdf(
            @RequestPart("file") MultipartFile file,
            @RequestPart("query") @NotBlank String query,
            @RequestPart(value = "options.caseSensitive", required = false) Boolean caseSensitive,
            @RequestPart(value = "options.maxSnippets", required = false) @Min(1) @Max(50) Integer maxSnippets,
            @RequestPart(value = "options.contextChars", required = false) @Min(40) @Max(500) Integer contextChars,
            @RequestPart(value = "options.useSemantic", required = false) Boolean useSemantic
    ) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Missing PDF file.");
        }
        // Defaults
        boolean cs = caseSensitive != null && caseSensitive;
        int ms = maxSnippets != null ? maxSnippets : 5;
        int cc = contextChars != null ? contextChars : 120;
        boolean us = useSemantic != null && useSemantic;

        List<String> pages = extractor.extractPages(file);
        if (pages.isEmpty()) {
            return new SearchResponse(query, 0, List.of());
        }

        SearchOptions opts = new SearchOptions(cs, ms, cc, us);
        return searchService.search(pages, query, opts);
    }
}


