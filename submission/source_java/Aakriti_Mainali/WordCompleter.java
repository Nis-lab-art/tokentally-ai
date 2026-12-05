package tokentally.completion;

import java.util.ArrayList;
import java.util.Comparator;

import tokentally.util.Heap;

/**
 * Word completion: the suggestions under the search box and the Compare box while typing. It
 * finds the words that start with the typed prefix in the {@link Trie} and keeps the most
 * frequent ones with a heap.
 *
 * @author Aakriti Mainali
 */
public class WordCompleter {

    // most frequent first, then a to z
    private static final Comparator<Trie.WordCount> BEST_FIRST = (a, b) -> a.count() != b.count()
            ? Integer.compare(b.count(), a.count())
            : a.word().compareTo(b.word());

    private final Trie trie;

    /** A completer over this trie. */
    public WordCompleter(Trie trie) {
        this.trie = trie;
    }

    /**
     * The most frequent words that start with the prefix: the trie gives the m words under the
     * prefix, {@link Heap#top} keeps the best {@code howMany}. O(P + m log k).
     */
    public ArrayList<String> complete(String prefix, int howMany) {
        ArrayList<String> out = new ArrayList<>();
        if (prefix == null || prefix.isBlank()) {
            return out;
        }
        for (Trie.WordCount best : Heap.top(trie.wordsWithPrefix(prefix.trim()), howMany, BEST_FIRST)) {
            out.add(best.word());
        }
        return out;
    }
}
