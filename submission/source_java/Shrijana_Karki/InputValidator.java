package tokentally.validation;

import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Data validation of what users type, with regular expressions: token amounts in the calculator
 * (2M, 500K, 1,000,000), money, percent, dates, model ids, search words and menu choices. Each
 * method either returns the value or says the text is wrong; it never throws on bad text.
 * {@code WorkloadParser} turns a wrong answer into a message for the form field.
 * {@link PriceChecks} checks what we crawled.
 *
 * @author Shrijana Karki
 */
public class InputValidator {

    // 2M, 500K, 1,000,000
    private static final Pattern TOKENS = Pattern.compile("^\\s*(\\d{1,3}(,\\d{3})+|\\d+(\\.\\d+)?)\\s*([kKmMbB])?\\s*(tokens?)?\\s*$");
    // $50, 49.99
    private static final Pattern MONEY = Pattern.compile("^\\s*\\$?\\s*(\\d{1,3}(,\\d{3})+|\\d+)(\\.\\d{1,2})?\\s*$");
    private static final Pattern DATE = Pattern.compile("^(\\d{4})-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01])$");
    // model ids
    private static final Pattern MODEL = Pattern.compile("^[a-z][a-z0-9]*(?:[-.][a-z0-9]+)*$");
    private static final Pattern WORD = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9._\\- ]{0,60}$");
    private static final Pattern PERCENT = Pattern.compile("^\\s*(100|\\d{1,2})(\\.\\d+)?\\s*%?\\s*$");

    private static final double MAX_TOKENS = 1e15;

    /** A token amount like 2M, 500K, 1,000,000 or 2.5k tokens, or -1 when the text is not one. */
    public static long tokens(String text) {
        if (text == null) {
            return -1;
        }
        Matcher m = TOKENS.matcher(text);
        if (!m.matches()) {
            return -1;
        }
        double n = Double.parseDouble(m.group(1).replace(",", ""));
        String unit = m.group(4) == null ? "" : m.group(4).toLowerCase();
        if (unit.equals("k")) {
            n *= 1_000;
        } else if (unit.equals("m")) {
            n *= 1_000_000;
        } else if (unit.equals("b")) {
            n *= 1_000_000_000;
        }
        if (n > MAX_TOKENS) {
            return -1; // too big
        }
        return Math.round(n);
    }

    /** An amount of money like 50, $49.99 or 1,000, or -1 when the text is not one. */
    public static double money(String text) {
        if (text == null || !MONEY.matcher(text).matches()) {
            return -1;
        }
        return Double.parseDouble(text.replace("$", "").replace(",", "").trim());
    }

    /** Whether the text is a real date like 2026-12-02 (the regex checks the form, LocalDate the day). */
    public static boolean date(String text) {
        if (text == null || !DATE.matcher(text.trim()).matches()) {
            return false;
        }
        try {
            LocalDate.parse(text.trim());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Whether the text looks like a model id: lowercase letters and digits joined by - or . */
    public static boolean modelName(String text) {
        return text != null && MODEL.matcher(text.trim().toLowerCase()).matches();
    }

    /** Whether the text is a safe search: letters, digits, spaces, dots, dashes and underscores, at most 61 characters. */
    public static boolean searchWord(String text) {
        return text != null && WORD.matcher(text.trim()).matches();
    }

    /** A percent from 0 to 100 as a share from 0 to 1, or -1 when the text is not one. */
    public static double percent(String text) {
        if (text == null || !PERCENT.matcher(text).matches()) {
            return -1;
        }
        return Double.parseDouble(text.replace("%", "").trim()) / 100.0;
    }

    /** A menu number from 1 to max, or -1 when the text is not one. */
    public static int choice(String text, int max) {
        if (text == null || !text.trim().matches("\\d{1,2}")) {
            return -1;
        }
        int n = Integer.parseInt(text.trim());
        return n >= 1 && n <= max ? n : -1;
    }
}
