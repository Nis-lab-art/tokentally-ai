package tokentally.provider.xai;

import tokentally.crawler.Crawler;

/**
 * Crawler for the xAI pricing pages.
 *
 * @author Khem Raj Adhikari
 */
public class XaiCrawler implements Crawler {

    public String provider() {
        return "xai";
    }

    public String startUrl() {
        return "https://docs.x.ai/developers/pricing";
    }

    public boolean follow(String url) {
        return url.startsWith("https://docs.x.ai/developers/models");
    }
}
