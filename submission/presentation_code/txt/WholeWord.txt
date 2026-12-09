package tokentally.frequency;

import tokentally.index.Tokenizer;

/**
 * Checks that a match is a whole word, so "api" is not counted inside "rapid".
 *
 * @author Abhinav Pandey
 */
public class WholeWord {

    /** True if the match is not part of a longer word. */
    public static boolean at(String text, int start, int length) {
        int end = start + length;
        return !continuesBefore(text, start) && !continuesAfter(text, end);
    }

    // the word continues on the left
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

    // the word continues on the right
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
