package tokentally.catalog;

import java.util.ArrayList;

import tokentally.model.ModelPrice;

/**
 * Additional features: model list, model card, compare, free models and price warnings.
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

    /** The standard prices of up to 10 models, for the Compare tab. */
    public static ArrayList<ModelPrice> compare(ArrayList<ModelPrice> prices, String[] models) {
        ArrayList<ModelPrice> out = new ArrayList<>();
        if (models == null || models.length == 0) {
            throw new IllegalArgumentException("type at least one model name");
        }
        if (models.length > 10) {
            throw new IllegalArgumentException("compare up to 10 models at a time");
        }
        for (String m : models) {
            for (ModelPrice p : card(prices, m)) {
                if (p.tier.equals("standard")) {
                    out.add(p);
                }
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
