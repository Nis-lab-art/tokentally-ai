package tokentally.index;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Set;

import tokentally.model.Page;

/**
 * Inverted index: word → page → list of positions, with phrase search. Search looks words up
 * here instead of reading every page, page ranking scores pages from it, and its words are the
 * vocabulary of the spell checker and the trie ({@code SnapshotBuilder}).
 *
 * @author Abhinav Pandey
 */
public class InvertedIndex {

    private final HashMap<String, HashMap<String, ArrayList<Integer>>> index = new HashMap<>();
    // how often each word occurs on all pages together
    private final HashMap<String, Integer> totals = new HashMap<>();

    /**
     * Adds every word of a page with its position (0 for the first word, 1 for the next, ...).
     * Positions are added in order, so each list is sorted. O(words on the page).
     */
    public void add(Page page) {
        if (page == null || page.text == null || page.url == null) {
            return; // empty page
        }
        ArrayList<String> words = Tokenizer.words(page.text);
        for (int pos = 0; pos < words.size(); pos++) {
            String w = words.get(pos);
            if (!Tokenizer.hasLetter(w)) {
                continue;
            }
            index.computeIfAbsent(w, k -> new HashMap<>())
                 .computeIfAbsent(page.url, k -> new ArrayList<>())
                 .add(pos);
            totals.merge(w, 1, Integer::sum);
        }
    }

    /** The pages a word is on, each with its positions. A hash map lookup, O(1) on average. */
    public HashMap<String, ArrayList<Integer>> postings(String word) {
        if (word == null) {
            return new HashMap<>();
        }
        HashMap<String, ArrayList<Integer>> p = index.get(word.toLowerCase());
        return p == null ? new HashMap<>() : p;
    }

    /** How often a word occurs on one page. */
    public int count(String word, String url) {
        ArrayList<Integer> pos = postings(word).get(url);
        return pos == null ? 0 : pos.size();
    }

    /**
     * Phrase search by positions: the pages where the words occur next to each other, in order,
     * and how often. For every position p of the first word on a page, word k must be at p + k.
     * Searching "batch api" finds pages with "batch" at 120 and "api" at 121.
     */
    public HashMap<String, Integer> phrase(String phrase) {
        HashMap<String, Integer> hits = new HashMap<>();
        ArrayList<String> words = Tokenizer.words(phrase);
        if (words.isEmpty()) {
            return hits;
        }
        HashMap<String, ArrayList<Integer>> first = postings(words.get(0));
        for (String url : first.keySet()) {
            int found = 0;
            for (int start : first.get(url)) {
                boolean all = true;
                for (int k = 1; k < words.size() && all; k++) {
                    ArrayList<Integer> next = postings(words.get(k)).get(url);
                    all = next != null && next.contains(start + k);
                }
                if (all) {
                    found++;
                }
            }
            if (found > 0) {
                hits.put(url, found);
            }
        }
        return hits;
    }

    /** Every word in the index. */
    public Set<String> words() {
        return index.keySet();
    }

    /** How often a word occurs on all pages together. */
    public int total(String word) {
        return totals.getOrDefault(word.toLowerCase(), 0);
    }

    /** Every word with how often it occurs on all pages together. */
    public HashMap<String, Integer> totals() {
        return totals;
    }
}
