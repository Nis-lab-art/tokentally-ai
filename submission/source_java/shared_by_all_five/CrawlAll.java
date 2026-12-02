package tokentally.crawler;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.function.Consumer;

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

    /** Crawls and parses all providers without reporting while it runs. */
    public static ArrayList<String> run(DataStore store, int maxPages) throws Exception {
        return run(store, maxPages, line -> { });
    }

    /**
     * Crawls then parses all providers. Every page and every provider summary is also passed to
     * {@code progress} as soon as it happens, so the crawl can be followed live in a terminal.
     *
     * @return the summary lines of the whole crawl
     */
    public static ArrayList<String> run(DataStore store, int maxPages, Consumer<String> progress) throws Exception {
        return run(store, maxPages, progress, () -> false);
    }

    /**
     * Same crawl, but it ends early when {@code stop} becomes true. A provider that was stopped half
     * way keeps its old saved data, providers that finished keep their new data.
     */
    public static ArrayList<String> run(DataStore store, int maxPages, Consumer<String> progress,
                                        java.util.function.BooleanSupplier stop) throws Exception {
        ArrayList<String> log = new ArrayList<>();
        for (Provider provider : Providers.ALL) {
            String id = provider.id();
            if (stop.getAsBoolean()) {
                say(log, progress, id + " not crawled, the crawl was stopped, old saved data kept");
                continue;
            }
            WebCrawler crawler = new WebCrawler(maxPages, 2, 400, progress);
            crawler.stopWhen(stop);
            ArrayList<Page> pages = crawler.crawl(provider.crawler());
            if (stop.getAsBoolean()) {
                say(log, progress, id + " stopped half way, old saved data kept");
                continue;
            }
            if (crawler.startHtml == null) {
                say(log, progress, id + " failed, keeping the old saved data " + crawler.errors);
                continue;
            }
            // keep old data if parse fails
            int parsed;
            try {
                String startUrl = pages.isEmpty() ? provider.crawler().startUrl() : pages.get(0).url;
                parsed = provider.parser().parse(crawler.startHtml, startUrl).size();
            } catch (Exception e) {
                parsed = 0;
                say(log, progress, id + " parser error " + e.getMessage());
            }
            if (parsed == 0 && store.loadRaw(id) != null) {
                say(log, progress, id + " page changed and no price was found, keeping the old saved data");
                continue;
            }
            store.saveRaw(id, crawler.startHtml);
            store.savePages(id, pages);
            say(log, progress, id + " crawled " + pages.size() + " pages, " + parsed + " prices");
            for (String e : crawler.errors) {
                log.add("  " + e);
            }
        }
        ArrayList<ModelPrice> prices = reparse(store);
        say(log, progress, "combined " + prices.size() + " model prices from the five provider csv files");
        // only a crawl writes the price history, loading never does
        int moved = new PriceHistory(store.folder()).record(LocalDate.now().toString(), prices);
        say(log, progress, "price history: " + moved + " new or changed price lines");
        return log;
    }

    // one summary line, kept in the log and shown live
    private static void say(ArrayList<String> log, Consumer<String> progress, String line) {
        log.add(line);
        progress.accept(line);
    }

    /** Parses the saved pages, writes one csv per provider, then combines them into prices.csv. */
    public static ArrayList<ModelPrice> reparse(DataStore store) throws Exception {
        ArrayList<ModelPrice> all = parseSaved(store);
        for (Provider provider : Providers.ALL) {
            ArrayList<ModelPrice> mine = new ArrayList<>();
            for (ModelPrice p : all) {
                if (p.provider.equals(provider.id())) {
                    mine.add(p);
                }
            }
            if (!mine.isEmpty()) {
                store.savePricesFor(provider.id(), mine);
            }
        }
        return store.combine();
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
            try {
                all.addAll(provider.parser().parse(html, url));
            } catch (RuntimeException e) {
                // one broken parser must not stop the other four
                System.out.println(provider.id() + " parser failed, skipped: " + e);
            }
        }
        return all;
    }

    public static void main(String[] args) throws Exception {
        DataStore store = new DataStore(args.length > 0 ? args[0] : "../data");
        if (args.length > 1 && args[1].equals("--reparse")) {
            System.out.println("combined " + reparse(store).size() + " model prices");
            return;
        }
        run(store, 20, System.out::println);
    }
}
