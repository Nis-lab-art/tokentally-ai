package tokentally.api.dto;

/**
 * The calculator form as the page sends it. Every value is text; {@code WorkloadParser} checks it.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
public record RecommendRequest(
    String inputPerDay,
    String outputPerDay,
    String cachedPercent,
    String promptSize,
    String minContext,
    String budget,
    String batchOk,
    String skipFree,
    String provider) {
}
