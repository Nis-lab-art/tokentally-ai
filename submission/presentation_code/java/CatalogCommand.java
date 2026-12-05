package tokentally.cli.commands;

import java.util.ArrayList;

import tokentally.app.Engine;
import tokentally.cli.Menu;
import tokentally.model.ModelPrice;

/**
 * Menu options for the Models feature: list models, model card, and free models with price
 * warnings.
 *
 * @author Abhinav Pandey
 */
public class CatalogCommand {

    private final Menu menu;

    public CatalogCommand(Menu menu) {
        this.menu = menu;
    }

    public void listModels() {
        String provider = menu.ask("provider (openai, gemini, anthropic, zai, xai or enter for all)").toLowerCase();
        String tier = menu.ask("tier (standard, batch, flex ... or enter for all)").toLowerCase();
        ArrayList<ModelPrice> list = menu.engine().models(provider, tier);
        list.sort((a, b) -> Double.compare(a.input, b.input));
        Menu.printPrices(list);
        System.out.println(list.size() + " row(s), cheapest input first");
    }

    public void card() {
        Engine engine = menu.engine();
        String m = menu.ask("model id");
        ArrayList<ModelPrice> list = engine.card(m);
        if (list.isEmpty()) {
            ArrayList<String> close = engine.complete(m, 5);
            System.out.println("no model called " + m + (close.isEmpty() ? "" : ". maybe: " + String.join(", ", close)));
            return;
        }
        ModelPrice f = list.get(0);
        System.out.println(f.model + "  (" + f.provider + ")");
        System.out.println("context window: " + Menu.size(f.contextWindow) + "   max output: " + Menu.size(f.maxOutput));
        System.out.println("source: " + f.sourceUrl);
        Menu.printPrices(list);
    }

    public void freeAndWarnings() {
        System.out.println("free models:");
        Menu.printPrices(menu.engine().freeModels());
        System.out.println("warnings:");
        for (ModelPrice p : menu.engine().warnings()) {
            System.out.println("  " + p.provider + " " + p.model + " " + p.tier + ": " + p.notes);
        }
    }
}
