package tokentally.cli.commands;

import tokentally.cli.Menu;
import tokentally.validation.InputValidator;

/**
 * Menu options for data validation: check the crawled prices, and check one typed value with
 * the regex validator.
 *
 * @author Shrijana Karki
 */
public class ValidationCommand {

    private final Menu menu;

    public ValidationCommand(Menu menu) {
        this.menu = menu;
    }

    public void checkData() {
        System.out.printf("   %-10s %6s %7s %7s %10s %11s %11s %8s%n", "provider", "pages", "prices", "models", "no cached", "no context", "no max out", "flagged");
        for (var q : menu.engine().quality()) {
            System.out.printf("   %-10s %6d %7d %7d %10d %11d %11d %8d%n", q.provider(), q.pages(), q.prices(), q.models(), q.noCached(), q.noContext(), q.noMaxOutput(), q.flagged());
        }
        var probs = menu.engine().dataProblems();
        if (probs.isEmpty()) {
            System.out.println("all " + menu.engine().snapshot().prices().size() + " prices passed the checks");
        }
        probs.forEach((k, v) -> System.out.println(k + ": " + String.join(", ", v)));
    }

    public void checkInput() {
        System.out.println("what do you want to check?");
        String[] kinds = {"token amount (2M, 500K)", "money ($49.99)", "percent (20%)", "date (2026-11-24)", "model name", "search text"};
        for (int i = 0; i < kinds.length; i++) {
            System.out.println("   " + (i + 1) + "  " + kinds[i]);
        }
        int kind = InputValidator.choice(menu.ask("kind"), kinds.length);
        if (kind == -1) {
            throw new IllegalArgumentException("type a number from 1 to " + kinds.length);
        }
        String v = menu.ask("value");
        boolean ok;
        String reading = "";
        switch (kind) {
            case 1 -> {
                long n = InputValidator.tokens(v);
                ok = n >= 0;
                reading = ok ? n + " tokens" : "";
            }
            case 2 -> {
                double d = InputValidator.money(v);
                ok = d >= 0;
                reading = ok ? "$" + d : "";
            }
            case 3 -> {
                double d = InputValidator.percent(v);
                ok = d >= 0;
                reading = ok ? (d * 100) + " percent" : "";
            }
            case 4 -> ok = InputValidator.date(v);
            case 5 -> ok = InputValidator.modelName(v);
            default -> ok = InputValidator.searchWord(v);
        }
        System.out.println(ok ? "valid " + reading : "not valid, " + kinds[kind - 1] + " was expected");
    }
}
