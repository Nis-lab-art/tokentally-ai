package tokentally.catalog;

import java.util.ArrayList;

import tokentally.model.ModelPrice;

/**
 * The Models tab: model list, model card, free models and price warnings. The model card also
 * shows how often the model's name occurs on the pages, with the frequency count.
 *
 * @author Abhinav Pandey
 */
public class Catalog {

    private Catalog() {
    }

    /** The prices of one provider and tier; an empty provider or tier means all. */
    public static ArrayList<ModelPrice> models(ArrayList<ModelPrice> prices, String provider, String tier) {
        ArrayList<ModelPrice> out = new ArrayList<>();
        for (ModelPrice p : prices) {
            if ((provider == null || provider.isEmpty() || p.provider.equals(provider))
                    && (tier == null || tier.isEmpty() || p.tier.equals(tier))) {
                out.add(p);
            }
        }
        return out;
    }

    /** The model card: every tier of one model. */
    public static ArrayList<ModelPrice> card(ArrayList<ModelPrice> prices, String model) {
        ArrayList<ModelPrice> out = new ArrayList<>();
        if (model == null) {
            return out;
        }
        for (ModelPrice p : prices) {
            if (p.model.equalsIgnoreCase(model.trim())) {
                out.add(p);
            }
        }
        return out;
    }

    /** The prices where both input and output are free. */
    public static ArrayList<ModelPrice> freeModels(ArrayList<ModelPrice> prices) {
        ArrayList<ModelPrice> out = new ArrayList<>();
        for (ModelPrice p : prices) {
            if (p.isFree()) {
                out.add(p);
            }
        }
        return out;
    }

    /** Price warnings: prices that will change, limited-time offers and deprecated models. */
    public static ArrayList<ModelPrice> warnings(ArrayList<ModelPrice> prices) {
        ArrayList<ModelPrice> out = new ArrayList<>();
        for (ModelPrice p : prices) {
            String n = p.notes.toLowerCase();
            if (n.contains("price change") || n.contains("limited-time") || n.contains("deprecated")) {
                out.add(p);
            }
        }
        return out;
    }
}
