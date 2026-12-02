package tokentally.cli.commands;

import java.util.ArrayList;

import tokentally.cli.Menu;
import tokentally.cost.CostCalculator;
import tokentally.cost.Recommender;
import tokentally.cost.Workload;
import tokentally.cost.WorkloadParser;

/**
 * Menu option "workload cost calculator": asks for the workload one value at a time and prints
 * the cheapest models per month. Every answer is checked by {@link WorkloadParser} as soon as it
 * is typed, so the menu gives the same messages as the web page.
 *
 * @author Nishan Giri
 */
public class CostCommand {

    private final Menu menu;

    public CostCommand(Menu menu) {
        this.menu = menu;
    }

    public void calculate() {
        Workload w = new Workload();
        w.inputPerDay = WorkloadParser.tokens("inputPerDay", "input tokens per day",
                menu.ask("input tokens per day (like 2M or 500K)"), true);
        w.outputPerDay = WorkloadParser.tokens("outputPerDay", "output tokens per day",
                menu.ask("output tokens per day"), true);
        w.cachedShare = WorkloadParser.cachedShare(menu.ask("share of input that hits the cache in percent (enter for 0)"));
        w.batchOk = menu.ask("is batch processing fine? (y/n)").toLowerCase().startsWith("y");
        w.promptSize = Math.max(0, WorkloadParser.tokens("promptSize", "tokens in one request",
                menu.ask("tokens in one request (enter to skip)"), false));
        w.minContext = Math.max(0, WorkloadParser.tokens("minContext", "smallest context window",
                menu.ask("smallest context window you need (enter to skip)"), false));
        w.budget = WorkloadParser.budget(menu.ask("monthly budget in $ (enter for no limit)"));
        w.provider = menu.ask("only one provider? (enter for all)").toLowerCase();
        WorkloadParser.checkNotEmpty(w);

        ArrayList<Recommender.Pick> picks = menu.engine().recommend(w, 10);
        if (picks.isEmpty()) {
            System.out.println("no model fits, try a bigger budget or a smaller context");
            return;
        }
        System.out.println("cheapest models for this workload, per month:");
        int rank = 1;
        for (Recommender.Pick p : picks) {
            CostCalculator.Breakdown b = p.cost;
            System.out.printf("%2d. %-34s %-10s $%10.2f  (input $%.2f, cached $%.2f, output $%.2f) %s%s%n",
                    rank++, p.price.model, p.price.provider, b.total, b.input, b.cached, b.output, p.why,
                    b.longPrices ? ", long context prices" : "");
        }
    }
}
