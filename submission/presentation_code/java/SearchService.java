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
 * One search on the Search tab. This is where five features work together, in this order:
 *
 * <ol>
 *   <li>data validation: the query must pass the {@link InputValidator} regex;</li>
 *   <li>search frequency: the query is counted ({@link SearchFrequency});</li>
 *   <li>spell checking: every word that is not on the pages gets suggestions ({@link SpellChecker});</li>
 *   <li>page ranking: the best pages from the inverted index ({@link PageRanker}); when no page
 *       matches, the search runs again with the best suggestion for each word;</li>
 *   <li>phrase search: for two or more words, the pages with the exact phrase
 *       ({@link InvertedIndex#phrase});</li>
 * </ol>
 *
 * and last the models whose id contains the search.
 *
 * @author Abhinav Pandey
 */
public class SearchService {

    /** Everything one search found. */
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

    /** A search over these prices and the structures built from the pages. */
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
            throw new IllegalArgumentException("start with a letter or digit; use letters, digits, spaces, dots and dashes only (max 61 chars)");
        }
        SearchResult r = new SearchResult();
        r.query = query.trim().toLowerCase();
        r.timesSearched = searches.record(r.query);

        for (String w : Tokenizer.words(r.query)) {
            // numbers are not indexed, so they are not spell checked
            if (Tokenizer.hasLetter(w) && !spell.isKnown(w)) {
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
        // models match the corrected words when the spell checker had to fix the query
        String modelQuery = r.searchedInstead.isEmpty() ? r.query : r.searchedInstead;
        for (ModelPrice p : prices) {
            if (p.tier.equals("standard") && p.model.contains(modelQuery.replace(' ', '-'))) {
                r.models.add(p);
            }
        }
        return r;
    }
}
