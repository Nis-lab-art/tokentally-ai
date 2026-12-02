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

    /** Data quality of one provider: how much was crawled and how much is missing. */
    public record Quality(String provider, int pages, int prices, int models, int noCached,
                          int noContext, int noMaxOutput, int flagged) {
    }

    /** One quality line for every provider, in the order of the provider list. */
    public static ArrayList<Quality> quality(ArrayList<ModelPrice> prices, ArrayList<tokentally.model.Page> pages) {
        ArrayList<Quality> out = new ArrayList<>();
        for (tokentally.provider.Provider provider : tokentally.provider.Providers.ALL) {
            String id = provider.id();
            int pageCount = 0;
            for (tokentally.model.Page page : pages) {
                if (page.provider.equals(id)) {
                    pageCount++;
                }
            }
            java.util.HashSet<String> models = new java.util.HashSet<>();
            int count = 0;
            int noCached = 0;
            int noContext = 0;
            int noMaxOutput = 0;
            int flagged = 0;
            for (ModelPrice p : prices) {
                if (!p.provider.equals(id)) {
                    continue;
                }
                count++;
                models.add(p.model);
                noCached += p.cachedInput < 0 ? 1 : 0;
                noContext += p.contextWindow < 0 ? 1 : 0;
                noMaxOutput += p.maxOutput < 0 ? 1 : 0;
                flagged += InputValidator.problems(p).isEmpty() ? 0 : 1;
            }
            out.add(new Quality(id, pageCount, count, models.size(), noCached, noContext, noMaxOutput, flagged));
        }
        return out;
    }
}
