package tokentally.cost;

import tokentally.model.ModelPrice;

/**
 * The cost formula of the Workload Cost Calculator: the monthly cost of a workload on one model
 * price. {@link Recommender} runs it on every price.
 *
 * @author Nishan Giri
 */
public class CostCalculator {

    /** The monthly cost, split into its three parts. */
    public static class Breakdown {
        public double input;
        public double cached;
        public double output;
        public double total;
        public boolean longPrices;
    }

    /**
     * The monthly cost in dollars. Prices are per million tokens, so:
     *
     * <pre>
     * cachedTokens = input per day × cached share
     * input  = days × (input per day − cachedTokens) × input price / 1M
     * cached = days × cachedTokens × cached price / 1M   (input price when there is no cache price)
     * output = days × output per day × output price / 1M
     * total  = input + cached + output
     * </pre>
     *
     * When one request is at least the model's long prompt threshold, the long prompt prices are
     * used. O(1).
     */
    public static Breakdown monthly(ModelPrice p, Workload w) {
        if (!p.hasTokenPrice()) {
            throw new IllegalArgumentException(p.model + " has no token price");
        }
        if (w.inputPerDay < 0 || w.outputPerDay < 0 || w.cachedShare < 0 || w.cachedShare > 1) {
            throw new IllegalArgumentException("token amounts must be positive and the cached share between 0 and 1");
        }

        // long context prices
        boolean useLong = p.longThreshold > 0 && w.promptSize >= p.longThreshold && p.longInput >= 0;
        double inPrice = useLong ? p.longInput : p.input;
        double outPrice = useLong && p.longOutput >= 0 ? p.longOutput : p.output;
        double cachedPrice = useLong ? p.longCachedInput : p.cachedInput;
        if (cachedPrice < 0) {
            cachedPrice = inPrice; // no cache price, use input
        }

        double cachedTokens = w.inputPerDay * w.cachedShare;
        double uncachedTokens = w.inputPerDay - cachedTokens;

        Breakdown b = new Breakdown();
        b.longPrices = useLong;
        b.input = w.days * uncachedTokens * inPrice / 1_000_000.0;
        b.cached = w.days * cachedTokens * cachedPrice / 1_000_000.0;
        b.output = w.days * w.outputPerDay * outPrice / 1_000_000.0;
        b.total = b.input + b.cached + b.output;
        return b;
    }
}
