package tokentally.spellcheck;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;

import tokentally.util.Heap;

/**
 * Spell checking for the search box: when a search word is not on any crawled page, it suggests
 * the closest known words ("did you mean gemini?") and the search runs again with the best one.
 *
 * <p>Known words are every word of the crawled pages plus every model id, with how often each
 * one occurs ({@code SnapshotBuilder} builds this vocabulary). Closeness is the Levenshtein
 * distance from {@link EditDistance}, and a heap keeps the best few suggestions.
 *
 * @author Nishan Giri
 */
public class SpellChecker {

    /** One suggested word, how far it is from the typed word and how often it occurs. */
    public static class Suggestion {
        public String word;
        public int distance;
        public int frequency;

        Suggestion(String word, int distance, int frequency) {
            this.word = word;
            this.distance = distance;
            this.frequency = frequency;
        }
    }

    // closest first, then the more common word, then a to z so the order is always the same
    private static final Comparator<Suggestion> BEST_FIRST = (a, b) -> a.distance != b.distance
            ? Integer.compare(a.distance, b.distance)
            : a.frequency != b.frequency ? Integer.compare(b.frequency, a.frequency) : a.word.compareTo(b.word);

    private final HashMap<String, Integer> vocabulary;
    private final int maxDistance;

    /**
     * A spell checker over a vocabulary.
     *
     * @param vocabulary every known word and how often it occurs
     * @param maxDistance words further away than this are never suggested (we use 2)
     */
    public SpellChecker(HashMap<String, Integer> vocabulary, int maxDistance) {
        this.vocabulary = vocabulary;
        this.maxDistance = maxDistance;
    }

    /** Whether the word is in the vocabulary. A hash map lookup, O(1) on average. */
    public boolean isKnown(String word) {
        if (word == null) {
            return false;
        }
        return vocabulary.containsKey(word.toLowerCase());
    }

    /**
     * The closest known words: closest first, then the more common one.
     *
     * <ol>
     *   <li>skip every known word whose length differs by more than {@code maxDistance}, its
     *       distance can not be small enough;</li>
     *   <li>compute the edit distance to the rest and keep those within {@code maxDistance};</li>
     *   <li>take the best {@code howMany} with {@link Heap#top}.</li>
     * </ol>
     *
     * <p>O(V · a · b) for V known words of length about b and a typed word of length a. The heap
     * adds O(c log k) for c candidates and k suggestions.
     */
    public ArrayList<Suggestion> suggest(String word, int howMany) {
        if (word == null || word.isBlank()) {
            return new ArrayList<>(); // empty word
        }
        String typed = word.toLowerCase();
        ArrayList<Suggestion> candidates = new ArrayList<>();
        for (String known : vocabulary.keySet()) {
            // length too different
            if (Math.abs(known.length() - typed.length()) > maxDistance) {
                continue;
            }
            int distance = EditDistance.between(typed, known);
            if (distance <= maxDistance && distance > 0) {
                candidates.add(new Suggestion(known, distance, vocabulary.get(known)));
            }
        }
        return Heap.top(candidates, howMany, BEST_FIRST);
    }
}
