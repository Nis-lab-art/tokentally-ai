package tokentally.crawler;

/**
 * The crawler of one provider.
 *
 * @author Aakriti Mainali
 * @author Abhinav Pandey
 * @author Khem Raj Adhikari
 * @author Nishan Giri
 * @author Shrijana Karki
 */
public interface Crawler {

    String provider();

    String startUrl();

    // follow this link?
    boolean follow(String url);
}
