package tokentally.crawler;

import java.time.LocalDate;
import java.util.ArrayList;

import tokentally.model.ModelPrice;
import tokentally.model.Page;
import tokentally.provider.Provider;
import tokentally.provider.Providers;
import tokentally.storage.DataStore;
import tokentally.storage.PriceHistory;

/**
 * Crawls every provider and saves the pages and prices, or parses the saved pages again.
 *
 * @author Aakriti Mainali
 * @author Abhinav Pandey
 * @author Khem Raj Adhikari
 * @author Nishan Giri
 * @author Shrijana Karki
 */
public class CrawlAll {

    // crawl then parse
    public static ArrayList<String> run(DataStore store, int maxPages) throws Exception {
        ArrayList<String> log = new ArrayList<>();
        for (Provider provider : Providers.ALL) {
            String id = provider.id();
            WebCrawler crawler = new WebCrawler(maxPages, 2, 400);
            ArrayList<Page> pages = crawler.crawl(provider.crawler());
            if (crawler.startHtml == null) {
                log.add(id + " failed, keeping the old saved data " + crawler.errors);
                continue;
            }
            // keep old data if parse fails
            int parsed;
            try {
                String startUrl = pages.isEmpty() ? provider.crawler().startUrl() : pages.get(0).url;
                parsed = provider.parser().parse(crawler.startHtml, startUrl).size();
            } catch (Exception e) {
                parsed = 0;
                log.add(id + " parser error " + e.getMessage());
            }
            if (parsed == 0 && store.loadRaw(id) != null) {
                log.add(id + " page changed and no price was found, keeping the old saved data");
                continue;
            }
            store.saveRaw(id, crawler.startHtml);
            store.savePages(id, pages);
            log.add(id + " crawled " + pages.size() + " pages, " + parsed + " prices");
            for (String e : crawler.errors) {
                log.add("  " + e);
            }
        }
        ArrayList<ModelPrice> prices = parseSaved(store);
        store.savePrices(prices);
        log.add("parsed " + prices.size() + " model prices");
        // only a crawl writes the price history, loading never does
        int moved = new PriceHistory(store.folder()).record(LocalDate.now().toString(), prices);
        log.add("price history: " + moved + " new or changed price lines");
        return log;
    }

    // parse saved pages
    public static ArrayList<ModelPrice> parseSaved(DataStore store) throws Exception {
        ArrayList<ModelPrice> all = new ArrayList<>();
        ArrayList<Page> pages = store.loadPages();
        for (Provider provider : Providers.ALL) {
            String html = store.loadRaw(provider.id());
            if (html == null) {
                continue;
            }
            String url = provider.crawler().startUrl();
            for (Page p : pages) {
                if (p.provider.equals(provider.id())) {
                    url = p.url; // first page is pricing
                    break;
                }
            }
            all.addAll(provider.parser().parse(html, url));
        }
        return all;
    }

    public static void main(String[] args) throws Exception {
        DataStore store = new DataStore(args.length > 0 ? args[0] : "../data");
        for (String line : run(store, 20)) {
            System.out.println(line);
        }
    }
}
