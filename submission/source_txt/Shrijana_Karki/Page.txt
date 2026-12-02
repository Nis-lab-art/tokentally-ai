package tokentally.model;

/**
 * One crawled page: provider, url, title and text.
 *
 * @author Shrijana Karki
 */
public class Page {

    public String provider;
    public String url;
    public String title;
    public String text;

    public Page(String provider, String url, String title, String text) {
        this.provider = provider;
        this.url = url;
        this.title = title;
        this.text = text;
    }
}
