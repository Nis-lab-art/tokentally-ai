package tokentally.frequency;

/**
 * Knuth-Morris-Pratt search with an LPS table, one of the two matchers of the frequency count
 * (the model card's "Read more" links, menu option "frequency count of a word"). Counts
 * whole-word matches and the character comparisons it makes, so it can be compared with
 * {@link BoyerMoore}.
 *
 * @author Abhinav Pandey
 */
public class KMPMatcher {

    private final String word;
    private final int[] lps;
    /** Characters compared by the last {@link #count}. */
    public long comparisons;

    /**
     * Builds the LPS table of the word: {@code lps[i]} is the length of the longest proper prefix
     * of {@code word[0..i]} that is also a suffix of it. On a mismatch the search jumps back to
     * that length instead of starting over. O(m) for a word of m letters.
     */
    public KMPMatcher(String word) {
        if (word == null || word.isEmpty()) {
            throw new IllegalArgumentException("the word to search is empty");
        }
        this.word = word.toLowerCase();
        lps = new int[this.word.length()];
        int len = 0;
        int i = 1;
        while (i < this.word.length()) {
            if (this.word.charAt(i) == this.word.charAt(len)) {
                len++;
                lps[i] = len;
                i++;
            } else if (len > 0) {
                len = lps[len - 1];
            } else {
                lps[i] = 0;
                i++;
            }
        }
    }

    /**
     * Counts the whole-word matches in a lowercase text. The text is read once from left to right
     * and never goes back; on a mismatch only the position in the word moves back, to
     * {@code lps[j - 1]}. O(n + m) for a text of n characters.
     */
    public int count(String text) {
        int m = word.length();
        int found = 0;
        comparisons = 0;
        if (m == 0) {
            return 0;
        }
        int j = 0;
        for (int i = 0; i < text.length(); i++) {
            comparisons++;
            while (j > 0 && text.charAt(i) != word.charAt(j)) {
                j = lps[j - 1];
                comparisons++;
            }
            if (text.charAt(i) == word.charAt(j)) {
                j++;
            }
            if (j == m) {
                if (WholeWord.at(text, i - m + 1, m)) {
                    found++;
                }
                j = lps[j - 1];
            }
        }
        return found;
    }
}
