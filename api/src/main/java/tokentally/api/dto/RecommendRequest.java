package tokentally.api.dto;

// owner: Abhinav Pandey, Nishan Giri
// the calculator form as the page sends it. every value is text, WorkloadParser checks it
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
