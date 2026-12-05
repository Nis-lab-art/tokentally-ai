package tokentally.frequency;

import tokentally.index.Tokenizer;

/**
 * Checks that a match is a whole word and not part of a longer word, so "api" is not counted
 * inside "rapid" and "glm-5.3" is not counted inside "glm-5.3-flash".
 *
 * <p>A word ends where {@link Tokenizer} ends it: a letter or digit continues a word, and so does
 * "-", "." or "_" when a letter or digit follows it. So the frequency count and the inverted index
 * agree on what one word is. "glm-5.3." at the end of a sentence still counts, because nothing
 * follows the dot.
 *
 * @author Abhinav Pandey
 */
public class WholeWord {

    /** Whether the match of this length at this start is not glued to more of a word on either side. */
    public static boolean at(String text, int start, int length) {
        int end = start + length;
        return !continuesBefore(text, start) && !continuesAfter(text, end);
    }

    // the word goes on to the left: a letter or digit, or a joiner after a letter or digit
    private static boolean continuesBefore(String text, int start) {
        if (start == 0) {
            return false;
        }
        char before = text.charAt(start - 1);
        if (Tokenizer.isLetterOrDigit(before)) {
            return true;
        }
        return isJoiner(before) && start >= 2 && Tokenizer.isLetterOrDigit(text.charAt(start - 2));
    }

    // the word goes on to the right: a letter or digit, or a joiner before a letter or digit
    private static boolean continuesAfter(String text, int end) {
        if (end >= text.length()) {
            return false;
        }
        char after = text.charAt(end);
        if (Tokenizer.isLetterOrDigit(after)) {
            return true;
        }
        return isJoiner(after) && end + 1 < text.length() && Tokenizer.isLetterOrDigit(text.charAt(end + 1));
    }

    // the same joiners as Tokenizer
    private static boolean isJoiner(char c) {
        return c == '-' || c == '.' || c == '_';
    }
}
