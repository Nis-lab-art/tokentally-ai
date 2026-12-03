package tokentally.spellcheck;

/**
 * Levenshtein edit distance with a dynamic programming table. The spell checker uses it to find
 * how close a typed word is to each known word.
 *
 * @author Nishan Giri
 */
public class EditDistance {

    /**
     * The fewest single-letter inserts, deletes and replacements that turn {@code a} into
     * {@code b}. {@code d[i][j]} is the distance between the first i letters of a and the first j
     * letters of b; each cell is the cheapest of replace (diagonal), delete (above) and insert
     * (left). O(a · b) time and memory.
     */
    public static int between(String a, String b) {
        int[][] d = new int[a.length() + 1][b.length() + 1];
        // turning a prefix into the empty word costs one delete per letter, and the other way round
        for (int i = 0; i <= a.length(); i++) {
            d[i][0] = i;
        }
        for (int j = 0; j <= b.length(); j++) {
            d[0][j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int replace = d[i - 1][j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                int delete = d[i - 1][j] + 1;
                int insert = d[i][j - 1] + 1;
                d[i][j] = Math.min(replace, Math.min(delete, insert));
            }
        }
        return d[a.length()][b.length()];
    }
}
