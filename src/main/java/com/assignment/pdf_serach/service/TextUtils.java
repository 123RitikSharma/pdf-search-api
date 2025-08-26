package com.assignment.pdf_serach.service;

import java.util.*;
import java.util.regex.Pattern;

public final class TextUtils {
    private TextUtils() {}

    public static String normalize(String s, boolean caseSensitive) {
        return caseSensitive ? s : s.toLowerCase(Locale.ROOT);
    }

    public static List<String> tokenize(String text, boolean caseSensitive) {
        String t = normalize(text, caseSensitive);
        String[] parts = t.split("[^\\p{L}\\p{N}]+"); // letters/digits
        List<String> out = new ArrayList<>();
        for (String p : parts) {
            if (!p.isBlank()) out.add(p);
        }
        return out;
    }

    public static Map<String, Integer> termFreq(List<String> tokens) {
        Map<String, Integer> tf = new HashMap<>();
        for (String t : tokens) tf.merge(t, 1, Integer::sum);
        return tf;
    }

    public static double cosine(Map<String, Double> a, Map<String, Double> b) {
        if (a.isEmpty() || b.isEmpty()) return 0.0;
        Set<String> keys = new HashSet<>(a.keySet());
        keys.retainAll(b.keySet());
        double dot = 0.0;
        for (String k : keys) dot += a.get(k) * b.get(k);
        double na = 0.0, nb = 0.0;
        for (double v : a.values()) na += v * v;
        for (double v : b.values()) nb += v * v;
        if (na == 0 || nb == 0) return 0.0;
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    public static boolean looksLikePhrase(String query) {
        String q = query.trim();
        return (q.startsWith("\"") && q.endsWith("\"")) || q.contains(" ");
    }

    public static String stripQuotes(String q) {
        String t = q.trim();
        if ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'"))) {
            return t.substring(1, t.length() - 1);
        }
        return t;
    }

    public static boolean isLikelyPdf(byte[] header) {
        if (header == null || header.length < 4) return false;
        return header[0] == '%' && header[1] == 'P' && header[2] == 'D' && header[3] == 'F';
    }

    public static Pattern buildWordBoundaryPattern(String term, boolean caseSensitive) {
        String esc = Pattern.quote(term);
        int flags = caseSensitive ? 0 : Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
        return Pattern.compile("\\b" + esc + "\\b", flags);
    }
}

