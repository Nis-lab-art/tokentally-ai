package tokentally.catalog;

import java.util.ArrayList;

import tokentally.model.ModelPrice;

/**
 * The Models tab: model list, model card, free models and price warnings.
 *
 * @author Abhinav Pandey
 */
public class Catalog {

    private Catalog() {
    }

    /** Prices of one provider and tier; empty means all. */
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

    /** Model card: every tier of one model. */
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

    /** Prices where input and output are free. */
    public static ArrayList<ModelPrice> freeModels(ArrayList<ModelPrice> prices) {
        ArrayList<ModelPrice> out = new ArrayList<>();
        for (ModelPrice p : prices) {
            if (p.isFree()) {
                out.add(p);
            }
        }
        return out;
    }

    /** Prices that will change, limited-time offers and deprecated models. */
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
