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
        return "https://docs.grok.com/developers/pricing";
    }

    public boolean follow(String url) {
        // docs.x.ai redirects to docs.grok.com, so links on the page use the new host
        return url.startsWith("https://docs.grok.com/developers/models")
                || url.startsWith("https://docs.x.ai/developers/models");
    }
}
