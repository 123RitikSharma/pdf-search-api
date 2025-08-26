package com.assignment.pdf_serach.service;

import com.assignment.pdf_serach.model.Match;
import com.assignment.pdf_serach.model.SearchOptions;
import com.assignment.pdf_serach.model.SearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SearchServiceTest {

    private SearchService searchService;
    private List<String> pages;

    @BeforeEach
    void setUp() {
        searchService = new SearchService();

        pages = List.of(
                "Java is a programming language. Spring Boot makes Java development easy.",
                "I love JAVA and also use Python sometimes.",
                "Semantic search is more than keyword search."
        );
    }

    @Test
    void testKeywordSearch_caseInsensitive() {
        SearchOptions opts = new SearchOptions(false, 5, 20, false);
        SearchResponse resp = searchService.search(pages, "java", opts);

        assertNotNull(resp);
        assertTrue(resp.totalMatches() > 0);
        assertTrue(resp.matches().stream().anyMatch(m -> m.snippet().toLowerCase().contains("java")));
    }

    @Test
    void testKeywordSearch_caseSensitive() {
        SearchOptions opts = new SearchOptions(true, 5, 20, false);
        SearchResponse resp = searchService.search(pages, "JAVA", opts);

        // Case sensitive → should match only 1 page ("JAVA" in all caps)
        assertEquals(1, resp.totalMatches());
    }

    @Test
    void testPhraseSearch_withQuotes() {
        SearchOptions opts = new SearchOptions(false, 5, 20, false);
        SearchResponse resp = searchService.search(pages, "\"programming language\"", opts);

        assertEquals(1, resp.totalMatches());
        Match m = resp.matches().get(0);
        assertTrue(m.snippet().contains("programming language"));
        assertTrue(m.score() > 1.0); // phrase bonus applied
    }

    @Test
    void testNoMatchesFound() {
        SearchOptions opts = new SearchOptions(false, 5, 20, false);
        SearchResponse resp = searchService.search(pages, "nonexistentword", opts);

        assertNotNull(resp);
        assertEquals(0, resp.totalMatches());
        assertTrue(resp.matches().isEmpty());
    }

    @Test
    void testMaxSnippetsLimit() {
        SearchOptions opts = new SearchOptions(false, 1, 20, false); // only 1 allowed
        SearchResponse resp = searchService.search(pages, "java", opts);

        assertNotNull(resp);
        assertTrue(resp.totalMatches() >= 1);
        assertEquals(1, resp.matches().size()); // truncated
    }


    @Test
    void testEmptyPages() {
        SearchOptions opts = new SearchOptions(false, 5, 20, false);
        SearchResponse resp = searchService.search(List.of(), "java", opts);

        assertNotNull(resp);
        assertEquals(0, resp.totalMatches());
    }
}
