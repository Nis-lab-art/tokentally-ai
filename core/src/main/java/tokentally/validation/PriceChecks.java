package tokentally.validation;

import java.util.ArrayList;
import java.util.LinkedHashMap;

import tokentally.model.ModelPrice;

/**
 * Runs the price sanity checks of InputValidator on every crawled price.
 *
 * @author Shrijana Karki
 */
public class PriceChecks {

    private PriceChecks() {
    }

    /** Suspicious prices, keyed by provider, model and tier. */
    public static LinkedHashMap<String, ArrayList<String>> problems(ArrayList<ModelPrice> prices) {
        LinkedHashMap<String, ArrayList<String>> out = new LinkedHashMap<>();
        for (ModelPrice p : prices) {
            ArrayList<String> probs = InputValidator.problems(p);
            if (!probs.isEmpty()) {
                out.put(p.provider + " " + p.model + " " + p.tier, probs);
            }
        }
        return out;
    }
}
