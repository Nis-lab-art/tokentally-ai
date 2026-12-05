package tokentally.cost;

import tokentally.validation.InputValidator;

/**
 * Turns the text of the calculator form into a {@link Workload}, using the regex checks of
 * {@link InputValidator}. This is the only place that does it: the web page, the menu and the
 * error handling demo all use it, so they all give the same messages.
 *
 * <p>Every problem is a {@link FieldProblem} that names the form field it belongs to, so the
 * web page can mark that field.
 *
 * @author Nishan Giri
 */
public final class WorkloadParser {

    /** A problem with one form field. */
    public static class FieldProblem extends IllegalArgumentException {

        /** Name of the form field, for example {@code inputPerDay}. */
        public final String field;

        /** A problem with the named field and a message that says what to type instead. */
        public FieldProblem(String field, String message) {
            super(message);
            this.field = field;
        }
    }

    private WorkloadParser() {
    }

    /**
     * Reads a whole calculator form. Empty text means the value was not given. The checks run
     * in the order of the form, so the first wrong field is reported.
     *
     * @return the workload, never {@code null}
     * @throws FieldProblem when a value is wrong, or when there are no tokens at all
     */
    public static Workload parse(String inputPerDay, String outputPerDay, String cachedPercent, String promptSize,
            String minContext, String budget, String batchOk, String skipFree, String provider) {
        Workload workload = new Workload();
        workload.inputPerDay = tokens("inputPerDay", "input tokens per day", inputPerDay, true);
        workload.outputPerDay = tokens("outputPerDay", "output tokens per day", outputPerDay, true);
        workload.promptSize = Math.max(0, tokens("promptSize", "tokens in one request", promptSize, false));
        workload.minContext = Math.max(0, tokens("minContext", "smallest context window", minContext, false));
        workload.cachedShare = cachedShare(cachedPercent);
        workload.budget = budget(budget);
        checkNotEmpty(workload);
        workload.batchOk = Boolean.parseBoolean(clean(batchOk));
        workload.skipFree = Boolean.parseBoolean(clean(skipFree));
        workload.provider = clean(provider).toLowerCase();
        return workload;
    }

    /**
     * Reads a token amount like 2M, 500K or 1,000,000.
     *
     * @param field name of the form field, used in the problem
     * @param label what the amount is, used in the message
     * @param required whether empty text is a problem
     * @return the amount, or -1 when the text is empty and the amount is not required
     * @throws FieldProblem when the text is not a token amount
     */
    public static long tokens(String field, String label, String text, boolean required) {
        String value = clean(text);
        if (value.isEmpty()) {
            if (required) {
                throw new FieldProblem(field, "enter the " + label + ", for example 2M or 500K");
            }
            return -1;
        }
        long amount = InputValidator.tokens(value);
        if (amount < 0) {
            throw new FieldProblem(field, "\"" + value + "\" is not a valid amount for " + label
                    + ", use 2M, 500K or 1,000,000 (not above 1000 trillion)");
        }
        return amount;
    }

    /**
     * Reads the share of the input that hits the cache, in percent.
     *
     * @return the share from 0 to 1, or 0 when the text is empty
     * @throws FieldProblem when the text is not a number from 0 to 100
     */
    public static double cachedShare(String text) {
        String value = clean(text);
        if (value.isEmpty()) {
            return 0;
        }
        double share = InputValidator.percent(value);
        if (share < 0) {
            throw new FieldProblem("cachedPercent", "the cached share must be a number from 0 to 100");
        }
        return share;
    }

    /**
     * Reads the monthly budget in dollars.
     *
     * @return the budget, or -1 (no limit) when the text is empty
     * @throws FieldProblem when the text is not an amount of money
     */
    public static double budget(String text) {
        String value = clean(text);
        if (value.isEmpty()) {
            return -1;
        }
        double money = InputValidator.money(value);
        if (money < 0) {
            throw new FieldProblem("budget", "the budget should look like 50 or $49.99");
        }
        return money;
    }

    /**
     * Stops a workload with no input and no output tokens.
     *
     * @throws FieldProblem when both amounts are zero
     */
    public static void checkNotEmpty(Workload workload) {
        if (workload.inputPerDay + workload.outputPerDay <= 0) {
            throw new FieldProblem("inputPerDay", "enter some input or output tokens, a workload of zero costs nothing");
        }
    }

    private static String clean(String text) {
        return text == null ? "" : text.trim();
    }
}
