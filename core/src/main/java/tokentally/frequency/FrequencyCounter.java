package tokentally.frequency;

import java.util.ArrayList;

import tokentally.model.Page;

/**
 * Frequency count: how often a word occurs on crawled pages, counted with both
 * {@link BoyerMoore} and {@link KMPMatcher}. Both must give the same count; their character
 * comparisons show which one read less of the text.
 *
 * @author Abhinav Pandey
 */
public class FrequencyCounter {

    /** The count on one page, by both matchers, and the characters each compared. */
    public static class Result {
        public String url;
        public int boyerMoore;
        public int kmp;
        public long bmComparisons;
        public long kmpComparisons;
    }

    /** Counts the word on one page with both matchers. */
    public static Result count(String word, Page page) {
        checkWord(word);
        return count(new BoyerMoore(word), new KMPMatcher(word), page);
    }

    /**
     * Counts the word on every page and keeps the pages where it occurs. Both matchers are built
     * once (O(m) preprocessing for KMP) and then read each page, so the word is not prepared again
     * for every page.
     */
    public static ArrayList<Result> countAll(String word, ArrayList<Page> pages) {
        ArrayList<Result> list = new ArrayList<>();
        if (pages.isEmpty()) {
            return list;
        }
        checkWord(word);
        BoyerMoore bm = new BoyerMoore(word);
        KMPMatcher kmp = new KMPMatcher(word);
        for (Page p : pages) {
            Result r = count(bm, kmp, p);
            if (r.boyerMoore > 0) {
                list.add(r);
            }
        }
        return list;
    }

    // one page with matchers that are already built; count() resets their comparisons
    private static Result count(BoyerMoore bm, KMPMatcher kmp, Page page) {
        if (page == null) {
            throw new IllegalArgumentException("no page to count in");
        }
        String text = page.text == null ? "" : page.text.toLowerCase();
        Result r = new Result();
        r.url = page.url;
        r.boyerMoore = bm.count(text);
        r.bmComparisons = bm.comparisons;
        r.kmp = kmp.count(text);
        r.kmpComparisons = kmp.comparisons;
        return r;
    }

    private static void checkWord(String word) {
        if (word == null || word.isBlank()) {
            throw new IllegalArgumentException("type a word to count");
        }
    }
}
