package tokentally.index;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Set;

import tokentally.model.Page;

/**
 * Inverted index: word, then page, then positions. It finds a word without reading every page.
 *
 * @author Abhinav Pandey
 */
public class InvertedIndex {

    private final HashMap<String, HashMap<String, ArrayList<Integer>>> index = new HashMap<>();
    // how often each word occurs on all pages
    private final HashMap<String, Integer> totals = new HashMap<>();

    /** Adds every word of a page with its position. O(words on the page). */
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

    /** The pages a word is on, with positions. O(1) on average. */
    public HashMap<String, ArrayList<Integer>> postings(String word) {
        if (word == null) {
            return new HashMap<>();
        }
        HashMap<String, ArrayList<Integer>> p = index.get(word.toLowerCase());
        return p == null ? new HashMap<>() : p;
    }

    /** How often a word is on one page. */
    public int count(String word, String url) {
        ArrayList<Integer> pos = postings(word).get(url);
        return pos == null ? 0 : pos.size();
    }

    /** Phrase search: the pages where the words are next to each other, in order, and how often. */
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

    /** How often a word occurs on all pages. */
    public int total(String word) {
        return totals.getOrDefault(word.toLowerCase(), 0);
    }

    /** Every word with its total count. */
    public HashMap<String, Integer> totals() {
        return totals;
    }
}
