package tokentally.frequency;

/**
 * Boyer-Moore search with the bad character and good suffix rules, the other matcher of the
 * frequency count (see {@link KMPMatcher}). Counts whole-word matches and the character
 * comparisons it makes.
 *
 * @author Abhinav Pandey
 */
public class BoyerMoore {

    private final String word;
    // last position of each character in the word, -1 when it is not in it; one slot per
    // possible Java char, so a lookup is O(1)
    private final int[] lastSeen = new int[65536];
    // how far the word may move when the letters after position j matched
    private final int[] suffixJump;
    /** Characters compared by the last {@link #count}. */
    public long comparisons;

    /**
     * Builds the two tables. Bad character: the last position of each letter in the word, O(m).
     * Good suffix: for each position, the smallest shift that lines the matched end of the word up
     * with an equal part of the word again. It is found by trying every shift, O(m³), which is
     * fine for words of a few dozen letters.
     */
    public BoyerMoore(String word) {
        if (word == null || word.isEmpty()) {
            throw new IllegalArgumentException("the word to search is empty");
        }
        this.word = word.toLowerCase();
        int m = this.word.length();

        // bad character table
        for (int i = 0; i < lastSeen.length; i++) {
            lastSeen[i] = -1;
        }
        for (int i = 0; i < m; i++) {
            lastSeen[this.word.charAt(i)] = i;
        }

        // good suffix table
        suffixJump = new int[m + 1];
        for (int j = -1; j < m; j++) {
            for (int jump = 1; jump <= m; jump++) {
                boolean fits = true;
                for (int i = j + 1; i < m && fits; i++) {
                    if (i - jump >= 0 && this.word.charAt(i - jump) != this.word.charAt(i)) {
                        fits = false;
                    }
                }
                if (fits && j >= 0 && j - jump >= 0 && this.word.charAt(j - jump) == this.word.charAt(j)) {
                    fits = false;
                }
                if (fits) {
                    suffixJump[j + 1] = jump;
                    break;
                }
            }
        }
    }

    /**
     * Counts the whole-word matches in a lowercase text. The word is compared from its last letter
     * backwards; on a mismatch it moves right by the bigger of the two rules, so many characters
     * of the text are never read. O(n / m) in the best case, O(n · m) in the worst.
     */
    public int count(String text) {
        int m = word.length();
        int n = text.length();
        int found = 0;
        comparisons = 0;
        if (m == 0) {
            return 0;
        }
        int s = 0;
        while (s <= n - m) {
            int j = m - 1;
            while (j >= 0) {
                comparisons++;
                if (word.charAt(j) != text.charAt(s + j)) {
                    break;
                }
                j--;
            }
            if (j < 0) {
                if (WholeWord.at(text, s, m)) {
                    found++;
                }
                s += suffixJump[0];
            } else {
                int bad = j - lastSeen[text.charAt(s + j)];
                s += Math.max(bad, suffixJump[j + 1]);
            }
        }
        return found;
    }
}
