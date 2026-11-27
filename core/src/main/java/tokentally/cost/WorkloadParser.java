package tokentally.cost;

import tokentally.validation.InputValidator;

// owner: Nishan Giri
// turns the calculator form text into a Workload, using the regex checks of InputValidator.
// every problem names the form field it belongs to, so the page can mark that field
public final class WorkloadParser {

    // a problem with one form field
    public static class FieldProblem extends IllegalArgumentException {
        public final String field;

        public FieldProblem(String field, String message) {
            super(message);
            this.field = field;
        }
    }

    private WorkloadParser() {
    }

    // empty text means: not given. checks run in the order of the form
    public static Workload parse(String inputPerDay, String outputPerDay, String cachedPercent, String promptSize,
            String minContext, String budget, String batchOk, String skipFree, String provider) {
        Workload workload = new Workload();
        workload.inputPerDay = tokens("inputPerDay", "input tokens per day", inputPerDay, true);
        workload.outputPerDay = tokens("outputPerDay", "output tokens per day", outputPerDay, true);
        workload.promptSize = Math.max(0, tokens("promptSize", "tokens in one request", promptSize, false));
        workload.minContext = Math.max(0, tokens("minContext", "smallest context window", minContext, false));
        String cached = clean(cachedPercent);
        if (!cached.isEmpty()) {
            workload.cachedShare = InputValidator.percent(cached);
            if (workload.cachedShare < 0) {
                throw new FieldProblem("cachedPercent", "the cached share must be a number from 0 to 100");
            }
        }
        String money = clean(budget);
        if (!money.isEmpty()) {
            workload.budget = InputValidator.money(money);
            if (workload.budget < 0) {
                throw new FieldProblem("budget", "the budget should look like 50 or $49.99");
            }
        }
        if (workload.inputPerDay + workload.outputPerDay <= 0) {
            throw new FieldProblem("inputPerDay", "enter some input or output tokens, a workload of zero costs nothing");
        }
        workload.batchOk = Boolean.parseBoolean(clean(batchOk));
        workload.skipFree = Boolean.parseBoolean(clean(skipFree));
        workload.provider = clean(provider).toLowerCase();
        return workload;
    }

    // token amount like 2M, 500K or 1,000,000. -1 when not given and not required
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

    private static String clean(String text) {
        return text == null ? "" : text.trim();
    }
}
