package tokentally.search;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;

import tokentally.index.InvertedIndex;
import tokentally.index.Tokenizer;
import tokentally.model.ModelPrice;
import tokentally.ranking.PageRanker;
import tokentally.searchfrequency.SearchFrequency;
import tokentally.spellcheck.SpellChecker;
import tokentally.validation.InputValidator;

/**
 * One search: spell check, page ranking, phrase hits and matching models.
 *
 * @author Abhinav Pandey
 */
public class SearchService {

    public static class SearchResult {
        public String query;
        public int timesSearched;
        public ArrayList<String> unknownWords = new ArrayList<>();
        public LinkedHashMap<String, ArrayList<SpellChecker.Suggestion>> suggestions = new LinkedHashMap<>();
        public ArrayList<PageRanker.Result> pages = new ArrayList<>();
        public HashMap<String, Integer> phraseHits = new HashMap<>();
        public ArrayList<ModelPrice> models = new ArrayList<>();
        public String searchedInstead = ""; // suggestion used
    }

    private final ArrayList<ModelPrice> prices;
    private final InvertedIndex index;
    private final SpellChecker spell;
    private final PageRanker ranker;

    public SearchService(ArrayList<ModelPrice> prices, InvertedIndex index, SpellChecker spell, PageRanker ranker) {
        this.prices = prices;
        this.index = index;
        this.spell = spell;
        this.ranker = ranker;
    }

    /**
     * Runs one search.
     *
     * @param searches counts the query; it lives longer than one snapshot
     * @throws IllegalArgumentException when the query is empty or has symbols
     */
    public SearchResult search(String query, SearchFrequency searches) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("type something to search for");
        }
        if (!InputValidator.searchWord(query)) {
            throw new IllegalArgumentException("use letters, digits, spaces, dots and dashes only (max 60 chars)");
        }
        SearchResult r = new SearchResult();
        r.query = query.trim().toLowerCase();
        r.timesSearched = searches.record(r.query);

        for (String w : Tokenizer.words(r.query)) {
            if (!spell.isKnown(w)) {
                r.unknownWords.add(w);
                r.suggestions.put(w, spell.suggest(w, 5));
            }
        }
        r.pages = ranker.rank(r.query, 10);

        // retry with suggestion
        if (r.pages.isEmpty() && !r.unknownWords.isEmpty()) {
            StringBuilder fixed = new StringBuilder();
            boolean allFixed = true;
            for (String w : Tokenizer.words(r.query)) {
                ArrayList<SpellChecker.Suggestion> s = r.suggestions.get(w);
                if (s == null) {
                    fixed.append(w).append(' ');
                } else if (!s.isEmpty()) {
                    fixed.append(s.get(0).word).append(' ');
                } else {
                    allFixed = false;
                }
            }
            if (allFixed) {
                r.searchedInstead = fixed.toString().trim();
                r.pages = ranker.rank(r.searchedInstead, 10);
            }
        }
        if (Tokenizer.words(r.query).size() > 1) {
            r.phraseHits = index.phrase(r.query);
        }
        for (ModelPrice p : prices) {
            if (p.tier.equals("standard") && p.model.contains(r.query.replace(' ', '-'))) {
                r.models.add(p);
            }
        }
        return r;
    }
}
