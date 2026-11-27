package tokentally.api.dto;

/**
 * One crawled page in the page list.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
public record PageLink(String provider, String url, String title) {
}
