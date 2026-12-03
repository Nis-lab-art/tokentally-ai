package tokentally.cost;

/**
 * A workload: tokens per day and the limits the user sets in the cost calculator form.
 * {@link WorkloadParser} is the only place that makes one from form text.
 *
 * @author Nishan Giri
 */
public class Workload {

    public long inputPerDay;          // tokens per day
    public long outputPerDay;         // tokens per day
    public double cachedShare = 0;    // 0 to 1
    public boolean batchOk = false;   // batch or flex ok
    public long promptSize = 0;       // tokens per request
    public long minContext = 0;       // min context
    public double budget = -1;        // per month, -1 none
    public String provider = "";      // empty = all
    public boolean skipFree = false;  // hide free
    public int days = 30;             // per month
}
