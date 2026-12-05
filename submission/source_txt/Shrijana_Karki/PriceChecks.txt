package tokentally.validation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;

import tokentally.model.ModelPrice;
import tokentally.model.Page;
import tokentally.provider.Provider;
import tokentally.provider.Providers;

/**
 * Data validation of what we crawled: sanity checks on every parsed price (the model id must
 * match the {@link InputValidator} regex, the numbers must make sense) and the data quality per
 * provider. The About the data tab shows both. {@link InputValidator} checks what users type.
 *
 * @author Shrijana Karki
 */
public class PriceChecks {

    /** Data quality of one provider: how much was crawled and how much is missing. */
    public record Quality(String provider, int pages, int prices, int models, int noCached,
                          int noContext, int noMaxOutput, int flagged) {
    }

    private PriceChecks() {
    }

    /** What looks wrong with one parsed price, empty when it passes every check. */
    public static ArrayList<String> problemsOf(ModelPrice p) {
        ArrayList<String> out = new ArrayList<>();
        if (!InputValidator.modelName(p.model)) {
            out.add("odd model name " + p.model);
        }
        if (p.input < 0 && p.output < 0) {
            out.add("no input or output price");
        }
        if (p.cachedInput > 0 && p.input >= 0 && p.cachedInput > p.input) {
            out.add("cached input is more than input");
        }
        if (p.longInput >= 0 && p.input >= 0 && p.longInput < p.input) {
            out.add("long context input is cheaper than short");
        }
        if (p.input > 1000 || p.output > 1000) {
            out.add("price over $1000 per million tokens");
        }
        return out;
    }

    /** Suspicious prices, keyed by provider, model and tier. */
    public static LinkedHashMap<String, ArrayList<String>> problems(ArrayList<ModelPrice> prices) {
        LinkedHashMap<String, ArrayList<String>> out = new LinkedHashMap<>();
        for (ModelPrice p : prices) {
            ArrayList<String> found = problemsOf(p);
            if (!found.isEmpty()) {
                out.put(p.provider + " " + p.model + " " + p.tier, found);
            }
        }
        return out;
    }

    /** One quality line for every provider, in the order of the provider list. */
    public static ArrayList<Quality> quality(ArrayList<ModelPrice> prices, ArrayList<Page> pages) {
        ArrayList<Quality> out = new ArrayList<>();
        for (Provider provider : Providers.ALL) {
            String id = provider.id();
            int pageCount = 0;
            for (Page page : pages) {
                if (page.provider.equals(id)) {
                    pageCount++;
                }
            }
            HashSet<String> models = new HashSet<>();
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
                flagged += problemsOf(p).isEmpty() ? 0 : 1;
            }
            out.add(new Quality(id, pageCount, count, models.size(), noCached, noContext, noMaxOutput, flagged));
        }
        return out;
    }
}
