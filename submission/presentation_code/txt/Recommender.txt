package tokentally.cost;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;

import tokentally.model.ModelPrice;
import tokentally.util.Heap;

/**
 * The Workload Cost Calculator's answer: the cheapest models for a workload, cheapest first. It
 * prices every model with {@link CostCalculator} and keeps the cheapest with a heap.
 *
 * @author Nishan Giri
 */
public class Recommender {

    /** One recommended model: its price, its monthly cost and a short reason. */
    public static class Pick {
        public ModelPrice price;
        public CostCalculator.Breakdown cost;
        public String why;
    }

    // cheapest first, then the model name a to z
    private static final Comparator<Pick> CHEAPEST_FIRST = (a, b) -> {
        int c = Double.compare(a.cost.total, b.cost.total);
        return c != 0 ? c : a.price.model.compareTo(b.price.model);
    };

    /**
     * The cheapest models for a workload.
     *
     * <ol>
     *   <li>skip prices the workload rules out: tier (batch and flex only when allowed), free
     *       models when hidden, other providers, a context window that is too small, over budget;</li>
     *   <li>work out the monthly cost of the rest with {@link CostCalculator#monthly};</li>
     *   <li>keep the cheapest tier of each model in a hash map, so a model shows up once;</li>
     *   <li>{@link Heap#top} keeps the {@code howMany} cheapest models.</li>
     * </ol>
     *
     * <p>O(n + m log k) for n prices, m models and k picks.
     */
    public static ArrayList<Pick> recommend(ArrayList<ModelPrice> prices, Workload w, int howMany) {
        // cheapest tier per model
        HashMap<String, Pick> bestPerModel = new HashMap<>();
        for (ModelPrice p : prices) {
            if (!p.hasTokenPrice() || !tierAllowed(p.tier, w.batchOk)) {
                continue;
            }
            if (w.skipFree && p.isFree()) {
                continue;
            }
            if (!w.provider.isEmpty() && !p.provider.equals(w.provider)) {
                continue;
            }
            // context must fit
            if (w.minContext > 0 && (p.contextWindow < 0 || p.contextWindow < w.minContext)) {
                continue;
            }
            // one request must fit too, even when no minimum context is given
            if (p.contextWindow > 0 && w.promptSize > p.contextWindow) {
                continue;
            }
            Pick pick = new Pick();
            pick.price = p;
            pick.cost = CostCalculator.monthly(p, w);
            if (w.budget >= 0 && pick.cost.total > w.budget) {
                continue;
            }
            pick.why = reason(p, w);
            String key = p.provider + "|" + p.model;
            Pick old = bestPerModel.get(key);
            if (old == null || pick.cost.total < old.cost.total) {
                bestPerModel.put(key, pick);
            }
        }

        return Heap.top(bestPerModel.values(), howMany, CHEAPEST_FIRST);
    }

    // batch and flex if allowed
    static boolean tierAllowed(String tier, boolean batchOk) {
        if (tier.equals("standard")) {
            return true;
        }
        return batchOk && (tier.equals("batch") || tier.equals("flex"));
    }

    private static String reason(ModelPrice p, Workload w) {
        StringBuilder r = new StringBuilder(p.tier);
        if (p.isFree()) {
            r.append(", free");
        }
        if (p.contextWindow > 0) {
            r.append(", context ").append(p.contextWindow / 1000).append("k");
        } else if (w.minContext > 0) {
            r.append(", context not listed");
        }
        if (w.cachedShare > 0 && p.cachedInput < 0) {
            r.append(", no cache price");
        }
        return r.toString();
    }
}
