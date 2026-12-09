package tokentally.frequency;

/**
 * Boyer-Moore search: compares the word from the right and jumps ahead on a mismatch. Counts whole-word matches.
 *
 * @author Abhinav Pandey
 */
public class BoyerMoore {

    private final String word;
    // last position of each character in the word, -1 if it is not there
    private final int[] lastSeen = new int[65536];
    // how far to move when the letters after position j matched
    private final int[] suffixJump;
    /** Characters compared by the last count. */
    public long comparisons;

    /** Builds the two tables (bad character and good suffix). */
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

    /** Counts whole-word matches in a lowercase text. O(n / m) best case, O(n * m) worst case. */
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
                // without the good suffix table, the simple version would only use the bad
                // character rule and always move at least 1 (bad can be 0 or negative):
                //     s += Math.max(1, bad);
                // it is still correct; the good suffix rule only allows longer jumps
                s += Math.max(bad, suffixJump[j + 1]);
            }
        }
        return found;
    }
}
