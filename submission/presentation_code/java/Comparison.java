package tokentally.catalog;

import java.util.ArrayList;

import tokentally.model.ModelPrice;

/**
 * The Compare tab: the standard prices of up to 10 models side by side. A name that is not
 * found gets "did you mean" suggestions from word completion (the trie).
 *
 * @author Aakriti Mainali
 */
public class Comparison {

    private Comparison() {
    }

    /**
     * The standard prices of up to 10 models, for the Compare tab.
     *
     * @param prices all crawled prices
     * @param models the model ids to compare
     * @return the standard tier price of every model that was found
     */
    public static ArrayList<ModelPrice> compare(ArrayList<ModelPrice> prices, String[] models) {
        ArrayList<ModelPrice> out = new ArrayList<>();
        if (models == null || models.length == 0) {
            throw new IllegalArgumentException("type at least one model name");
        }
        if (models.length > 10) {
            throw new IllegalArgumentException("compare up to 10 models at a time");
        }
        for (String m : models) {
            for (ModelPrice p : Catalog.card(prices, m)) {
                if (p.tier.equals("standard")) {
                    out.add(p);
                }
            }
        }
        return out;
    }
}
