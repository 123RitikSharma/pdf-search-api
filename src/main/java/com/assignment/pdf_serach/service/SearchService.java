package com.assignment.pdf_serach.service;

import com.assignment.pdf_serach.model.Match;
import com.assignment.pdf_serach.model.SearchOptions;
import com.assignment.pdf_serach.model.SearchResponse;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class SearchService {

    public SearchResponse search(List<String> pages, String query, SearchOptions options) {
        if (pages == null) pages = List.of();
        boolean caseSensitive = options.caseSensitive();
        int maxSnippets = Math.max(1, options.maxSnippets());
        int context = Math.max(20, options.contextChars());

        String normQuery = TextUtils.normalize(query, caseSensitive);
        boolean treatAsPhrase = TextUtils.looksLikePhrase(normQuery);
        String phrase = TextUtils.stripQuotes(normQuery);

        // Precompute semantic vectors per page (TF-IDF light)
        List<Map<String, Double>> pageVecs = options.useSemantic() ? buildPageVectors(pages, caseSensitive) : List.of();
        Map<String, Double> queryVec = options.useSemantic() ? buildQueryVector(phrase, caseSensitive, pageVecs) : Map.of();

        List<Match> matches = new ArrayList<>();

        for (int p = 0; p < pages.size(); p++) {
            String pageTextOriginal = pages.get(p);
            String pageText = TextUtils.normalize(pageTextOriginal, caseSensitive);

            // Find matches
            if (treatAsPhrase) {
                matches.addAll(findPhraseMatches(p, pageText, pageTextOriginal, phrase, context));
            } else {
                matches.addAll(findKeywordMatches(p, pageText, pageTextOriginal, phrase, context));
            }
        }

        // Basic scoring:
        // base = 1.0 each
        // +0.4 if phrase match
        // + semantic page score * 0.6 (if enabled)
        if (options.useSemantic() && !pageVecs.isEmpty()) {
            for (int i = 0; i < matches.size(); i++) {
                Match m = matches.get(i);
                double sem = TextUtils.cosine(queryVec, pageVecs.get(m.page()));
                double base = m.score(); // from ctor
                double score = base + (0.6 * sem);
                matches.set(i, m.withScore(score));
            }
        }

        // Sort: score desc; then earlier page; then earlier index
        matches.sort(Comparator
                .comparingDouble(Match::score).reversed()
                .thenComparingInt(Match::page)
                .thenComparingInt(Match::startIndex));

        // Limit
        List<Match> top = matches.size() > maxSnippets ? matches.subList(0, maxSnippets) : matches;

        return new SearchResponse(query, matches.size(), new ArrayList<>(top));
    }

    private List<Match> findPhraseMatches(int pageIndex, String pageText, String original, String phrase, int context) {
        List<Match> out = new ArrayList<>();
        int from = 0;
        while (true) {
            int idx = pageText.indexOf(phrase, from);
            if (idx < 0) break;
            int end = idx + phrase.length();
            String snippet = buildSnippet(original, idx, end, context);
            double score = 1.0 + 0.4; // phrase bonus
            out.add(new Match(pageIndex + 1, snippet, idx, end, score));
            from = end;
        }
        return out;
    }

    private List<Match> findKeywordMatches(int pageIndex, String pageText, String original, String query, int context) {
        List<Match> out = new ArrayList<>();
        // Split into unique terms
        Set<String> terms = new LinkedHashSet<>(TextUtils.tokenize(query, true)); // already normalized
        for (String term : terms) {
            if (term.length() < 2) continue; // skip tiny tokens
            Pattern pat = TextUtils.buildWordBoundaryPattern(term, true); // already normalized
            Matcher m = pat.matcher(pageText);
            while (m.find()) {
                int s = m.start();
                int e = m.end();
                String snippet = buildSnippet(original, s, e, context);
                double score = 1.0; // keyword base
                out.add(new Match(pageIndex + 1, snippet, s, e, score));
            }
        }
        return out;
    }

    private String buildSnippet(String original, int start, int end, int ctx) {
        int s = Math.max(0, start - ctx);
        int e = Math.min(original.length(), end + ctx);
        String leftEllipsis = (s > 0) ? "…" : "";
        String rightEllipsis = (e < original.length()) ? "…" : "";
        return leftEllipsis + original.substring(s, e).trim() + rightEllipsis;
    }

    // ---- Semantic helpers (lightweight TF-IDF) ----

    private List<Map<String, Double>> buildPageVectors(List<String> pages, boolean caseSensitive) {
        List<List<String>> tokenized = new ArrayList<>();
        for (String page : pages) tokenized.add(TextUtils.tokenize(page, caseSensitive));

        List<Map<String, Integer>> tfPerPage = new ArrayList<>();
        for (List<String> toks : tokenized) tfPerPage.add(TextUtils.termFreq(toks));

        // IDF
        Map<String, Integer> df = new HashMap<>();
        for (Map<String, Integer> tf : tfPerPage) {
            for (String term : tf.keySet()) df.merge(term, 1, Integer::sum);
        }
        int N = pages.size();
        Map<String, Double> idf = new HashMap<>();
        for (Map.Entry<String, Integer> e : df.entrySet()) {
            double v = Math.log(1 + (double) N / (1 + e.getValue())); // smooth
            idf.put(e.getKey(), v);
        }

        // TF-IDF vectors
        List<Map<String, Double>> vecs = new ArrayList<>();
        for (Map<String, Integer> tf : tfPerPage) {
            Map<String, Double> v = new HashMap<>();
            for (Map.Entry<String, Integer> e : tf.entrySet()) {
                v.put(e.getKey(), e.getValue() * idf.getOrDefault(e.getKey(), 0.0));
            }
            vecs.add(v);
        }
        return vecs;
    }

    private Map<String, Double> buildQueryVector(String query, boolean caseSensitive, List<Map<String, Double>> pageVecs) {
        if (pageVecs.isEmpty()) return Map.of();
        // Use union of page terms' IDF as proxy (we don’t store IDF separately above; recompute quickly)
        Set<String> vocab = new HashSet<>();
        for (Map<String, Double> v : pageVecs) vocab.addAll(v.keySet());

        List<String> toks = TextUtils.tokenize(query, caseSensitive);
        Map<String, Integer> tf = TextUtils.termFreq(toks);

        // Approximate IDF: average weight across pages if present
        Map<String, Double> idfApprox = new HashMap<>();
        for (String term : tf.keySet()) {
            double avg = 0.0; int c = 0;
            for (Map<String, Double> v : pageVecs) {
                if (v.containsKey(term)) { avg += v.get(term); c++; }
            }
            idfApprox.put(term, c == 0 ? 1.0 : avg / c);
        }

        Map<String, Double> qv = new HashMap<>();
        for (Map.Entry<String, Integer> e : tf.entrySet()) {
            qv.put(e.getKey(), e.getValue() * idfApprox.getOrDefault(e.getKey(), 1.0));
        }
        return qv;
    }
}

