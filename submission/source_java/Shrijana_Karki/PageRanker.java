package tokentally.ranking;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;

import tokentally.index.InvertedIndex;
import tokentally.index.Tokenizer;
import tokentally.util.Heap;

/**
 * Page ranking for search: the "Official pricing pages" list, the pages that say the most about
 * the search come first. A page's score is how often the keywords occur on it, read from the
 * {@link InvertedIndex}; a heap keeps the best pages. Ties go to the page with more distinct
 * keywords.
 *
 * @author Shrijana Karki
 */
public class PageRanker {

    /** One ranked page: its score and how many different keywords it has. */
    public static class Result {
        public String url;
        public int score;
        public int keywordsFound;

        Result(String url) {
            this.url = url;
        }
    }

    // highest score first, then more distinct keywords, then the url a to z
    private static final Comparator<Result> BEST_FIRST = (a, b) -> {
        if (a.score != b.score) {
            return Integer.compare(b.score, a.score);
        }
        if (a.keywordsFound != b.keywordsFound) {
            return Integer.compare(b.keywordsFound, a.keywordsFound);
        }
        return a.url.compareTo(b.url);
    };

    private final InvertedIndex index;

    /** A ranker over this index. */
    public PageRanker(InvertedIndex index) {
        this.index = index;
    }

    /**
     * The best pages for a search.
     *
     * <ol>
     *   <li>split the search into keywords, each keyword counts once;</li>
     *   <li>for each keyword, the index gives the pages it is on and its positions there: the
     *       number of positions is added to the page's score and the page gets one more keyword;</li>
     *   <li>{@link Heap#top} keeps the best {@code howMany} pages.</li>
     * </ol>
     *
     * <p>O(h + n log k): h index entries for the keywords, n pages that have one, k pages kept.
     */
    public ArrayList<Result> rank(String query, int howMany) {
        if (query == null || query.isBlank() || howMany <= 0) {
            return new ArrayList<>(); // no keywords
        }
        HashMap<String, Result> byUrl = new HashMap<>();
        HashSet<String> seen = new HashSet<>();
        for (String keyword : Tokenizer.words(query)) {
            if (!seen.add(keyword)) {
                continue; // count once
            }
            for (var page : index.postings(keyword).entrySet()) {
                Result r = byUrl.computeIfAbsent(page.getKey(), Result::new);
                r.score += page.getValue().size();
                r.keywordsFound++;
            }
        }
        return Heap.top(byUrl.values(), howMany, BEST_FIRST);
    }
}
