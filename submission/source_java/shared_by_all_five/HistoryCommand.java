package tokentally.cli.commands;

import java.util.ArrayList;

import tokentally.app.Engine;
import tokentally.cli.Menu;
import tokentally.model.ModelPrice;
import tokentally.storage.PriceHistory;

/**
 * Menu option "price history and changes": new models and price changes found by the crawls.
 *
 * @author Aakriti Mainali
 * @author Abhinav Pandey
 * @author Khem Raj Adhikari
 * @author Nishan Giri
 * @author Shrijana Karki
 */
public class HistoryCommand {

    private final Menu menu;

    public HistoryCommand(Menu menu) {
        this.menu = menu;
    }

    public void show() throws Exception {
        Engine engine = menu.engine();
        ArrayList<PriceHistory.Change> changes = engine.history().changes();
        int lines = engine.history().load().size();
        System.out.println(lines + " price lines in the log, " + changes.size() + " price changes");
        if (changes.isEmpty()) {
            System.out.println("no price has changed yet, crawl again later to see changes");
        }
        for (PriceHistory.Entry e : engine.history().added()) {
            System.out.printf("   %s  new  %-10s %-30s %-9s input %s  output %s%n", e.date, e.provider, e.model, e.tier,
                ModelPrice.money(e.input), ModelPrice.money(e.output));
        }
        int shown = 0;
        for (PriceHistory.Change c : changes) {
            if (shown++ == 15) {
                break;
            }
            System.out.printf("   %s  %-10s %-30s %-9s input %s -> %s (%+.1f%%)  output %s -> %s (%+.1f%%)%n",
                c.after.date, c.after.provider, c.after.model, c.after.tier,
                ModelPrice.money(c.before.input), ModelPrice.money(c.after.input), c.inputPercent,
                ModelPrice.money(c.before.output), ModelPrice.money(c.after.output), c.outputPercent);
        }
    }
}
