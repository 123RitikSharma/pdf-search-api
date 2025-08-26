package com.assignment.pdf_serach.service;

import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class TextUtilsTest {

    @Test
    void testNormalize_caseSensitive() {
        assertEquals("Java", TextUtils.normalize("Java", true));
    }

    @Test
    void testNormalize_notCaseSensitive() {
        assertEquals("java", TextUtils.normalize("Java", false));
    }

    @Test
    void testTokenize_basic() {
        List<String> tokens = TextUtils.tokenize("Java, Spring Boot!", false);
        assertEquals(List.of("java", "spring", "boot"), tokens);
    }

    @Test
    void testTokenize_caseSensitive() {
        List<String> tokens = TextUtils.tokenize("Java JAVA", true);
        assertEquals(List.of("Java", "JAVA"), tokens);
    }

    @Test
    void testTokenize_emptyOrSymbols() {
        List<String> tokens = TextUtils.tokenize("!!!", false);
        assertTrue(tokens.isEmpty());
    }

    @Test
    void testTermFreq_countsCorrectly() {
        Map<String, Integer> freq = TextUtils.termFreq(List.of("java", "spring", "java"));
        assertEquals(2, freq.get("java"));
        assertEquals(1, freq.get("spring"));
    }

    @Test
    void testCosine_similarity() {
        Map<String, Double> a = Map.of("java", 1.0, "spring", 2.0);
        Map<String, Double> b = Map.of("java", 1.0, "spring", 2.0);
        assertEquals(1.0, TextUtils.cosine(a, b), 1e-9);
    }

    @Test
    void testCosine_emptyVectors() {
        assertEquals(0.0, TextUtils.cosine(Map.of(), Map.of("x", 1.0)));
        assertEquals(0.0, TextUtils.cosine(Map.of("x", 1.0), Map.of()));
    }

    @Test
    void testCosine_noOverlap() {
        Map<String, Double> a = Map.of("java", 1.0);
        Map<String, Double> b = Map.of("spring", 1.0);
        assertEquals(0.0, TextUtils.cosine(a, b));
    }

    @Test
    void testLooksLikePhrase_withQuotes() {
        assertTrue(TextUtils.looksLikePhrase("\"hello world\""));
    }

    @Test
    void testLooksLikePhrase_withSpaces() {
        assertTrue(TextUtils.looksLikePhrase("hello world"));
    }

    @Test
    void testLooksLikePhrase_singleWord() {
        assertFalse(TextUtils.looksLikePhrase("hello"));
    }

    @Test
    void testStripQuotes_doubleQuotes() {
        assertEquals("hello", TextUtils.stripQuotes("\"hello\""));
    }

    @Test
    void testStripQuotes_singleQuotes() {
        assertEquals("hello", TextUtils.stripQuotes("'hello'"));
    }

    @Test
    void testStripQuotes_noQuotes() {
        assertEquals("hello", TextUtils.stripQuotes("hello"));
    }

    @Test
    void testIsLikelyPdf_validHeader() {
        byte[] header = "%PDF".getBytes();
        assertTrue(TextUtils.isLikelyPdf(header));
    }

    @Test
    void testIsLikelyPdf_invalidHeader() {
        byte[] header = "ABCD".getBytes();
        assertFalse(TextUtils.isLikelyPdf(header));
    }

    @Test
    void testIsLikelyPdf_tooShort() {
        assertFalse(TextUtils.isLikelyPdf(new byte[] { '%', 'P' }));
    }

    @Test
    void testBuildWordBoundaryPattern_caseInsensitive() {
        Pattern p = TextUtils.buildWordBoundaryPattern("java", false);
        assertTrue(p.matcher("JAVA is great").find());
    }

    @Test
    void testBuildWordBoundaryPattern_caseSensitive() {
        Pattern p = TextUtils.buildWordBoundaryPattern("Java", true);
        assertTrue(p.matcher("Java is great").find());
        assertFalse(p.matcher("JAVA is great").find());
    }
}
