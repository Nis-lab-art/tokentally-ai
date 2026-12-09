package tokentally.index;

import java.util.ArrayList;

/**
 * Splits text into lowercase words. Keeps names like gpt-6.1 as one word.
 *
 * @author Abhinav Pandey
 */
public class Tokenizer {

    /** The words of a text, in order. One pass, O(n). */
    public static ArrayList<String> words(String text) {
        ArrayList<String> out = new ArrayList<>();
        StringBuilder w = new StringBuilder();
        for (int i = 0; i <= text.length(); i++) {
            char c = i < text.length() ? Character.toLowerCase(text.charAt(i)) : ' ';
            boolean letter = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9');
            boolean joiner = c == '-' || c == '.' || c == '_';
            if (letter || (joiner && w.length() > 0)) {
                w.append(c);
            } else if (w.length() > 0) {
                // drop . - _ at the end
                int end = w.length();
                while (end > 0 && !isLetterOrDigit(w.charAt(end - 1))) {
                    end--;
                }
                if (end > 0) {
                    out.add(w.substring(0, end));
                }
                w.setLength(0);
            }
        }
        return out;
    }

    /** True if c is an ASCII letter or digit. */
    public static boolean isLetterOrDigit(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9');
    }

    /** True if the word has a letter (pure numbers are not indexed). */
    public static boolean hasLetter(String w) {
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (c >= 'a' && c <= 'z') {
                return true;
            }
        }
        return false;
    }
}
