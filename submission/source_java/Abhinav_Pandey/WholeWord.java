package tokentally.frequency;

import tokentally.index.Tokenizer;

/**
 * Checks that a match is a whole word and not part of a longer word.
 *
 * @author Abhinav Pandey
 */
public class WholeWord {

    public static boolean at(String text, int start, int length) {
        if (start > 0 && Tokenizer.isLetterOrDigit(text.charAt(start - 1))) {
            return false;
        }
        int end = start + length;
        return end >= text.length() || !Tokenizer.isLetterOrDigit(text.charAt(end));
    }
}
