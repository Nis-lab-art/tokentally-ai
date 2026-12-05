package tokentally.app;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import tokentally.catalog.Catalog;
import tokentally.catalog.Comparison;
import tokentally.cost.Recommender;
import tokentally.cost.Workload;
import tokentally.cost.WorkloadParser;
import tokentally.crawler.CrawlAll;
import tokentally.frequency.FrequencyCounter;
import tokentally.model.ModelPrice;
import tokentally.model.Page;
import tokentally.patterns.PatternExtractor;
import tokentally.search.SearchService;
import tokentally.searchfrequency.SearchFrequency;
import tokentally.storage.DataStore;
import tokentally.storage.PriceHistory;
import tokentally.validation.InputValidator;
import tokentally.validation.PriceChecks;

/**
 * Entry point for the menu and the web app: loads the saved data and hands each request to its
 * feature. Every public method below is one thing a user can do, and its comment names the
 * feature (and the algorithm) that answers it. The algorithm map linked from the README has the whole map.
 *
 * @author Abhinav Pandey
 */
public class Engine {

    private final DataStore store;
    private final SearchFrequency searches;
    private final PriceHistory history;
    // the loaded data, swapped as a whole after a crawl so a request never sees half old, half new data
    private final AtomicReference<Snapshot> current = new AtomicReference<>();
    private volatile boolean stopCrawl;

    /** An engine on this data folder. Nothing is read until {@link #load}. */
    public Engine(String dataFolder) {
        Path folder = Path.of(dataFolder).toAbsolutePath().normalize();
        store = new DataStore(folder.toString());
        searches = new SearchFrequency(folder.resolve("search_history.txt"));
        history = new PriceHistory(folder);
    }

    /** Read the saved data. No crawl and no writes. */
    public void load() throws Exception {
        if (!store.hasData()) {
            throw new IllegalStateException("no saved data in " + store.folder()
                    + ", copy the data folder there or run a crawl first (./run.sh crawl)");
        }
        ArrayList<ModelPrice> prices = store.loadPrices();
        ArrayList<Page> pages = store.loadPages();
        if (prices.isEmpty() || pages.isEmpty()) {
            throw new IllegalStateException("the saved data in " + store.folder()
                    + " has no prices or no pages, run a crawl first (./run.sh crawl)");
        }
        current.set(SnapshotBuilder.build(prices, pages));
    }

    /**
     * Crawl again, one crawl at a time. The old data stays in use until the new snapshot is ready.
     *
     * @param progress receives every crawled page and provider summary as it happens
     */
    public synchronized ArrayList<String> recrawl(Consumer<String> progress) throws Exception {
        stopCrawl = false;
        ArrayList<String> log = CrawlAll.run(store, 20, progress, () -> stopCrawl);
        current.set(SnapshotBuilder.build(store.loadPrices(), store.loadPages()));
        stopCrawl = false;
        return log;
    }

    /** Asks a running crawl to stop before its next page. Pages already saved stay. */
    public void stopCrawl() {
        stopCrawl = true;
    }

    /** The loaded data. Read it once per request and use that one object. */
    public Snapshot snapshot() {
        Snapshot s = current.get();
        if (s == null) {
            throw new IllegalStateException("the data is not loaded yet");
        }
        return s;
    }

    /** The saved files in the data folder. */
    public DataStore store() {
        return store;
    }

    /** Search frequency: how often each search was made (kept across crawls). */
    public SearchFrequency searches() {
        return searches;
    }

    /** Price history: every crawled price with its date. */
    public PriceHistory history() {
        return history;
    }

    // ---------------- search ----------------

    /**
     * Search tab. {@link SearchService} runs data validation, search frequency, spell checking,
     * page ranking and phrase search for one query.
     */
    public SearchService.SearchResult search(String query) {
        return snapshot().search().search(query, searches);
    }

    /** Word completion while typing: trie plus heap ({@code WordCompleter}). */
    public ArrayList<String> complete(String prefix, int howMany) {
        if (prefix == null) {
            return new ArrayList<>();
        }
        return snapshot().completer().complete(prefix.trim().toLowerCase(), howMany);
    }

    /**
     * Frequency count of a word with Boyer-Moore and KMP, on one page or on every page when the
     * url is empty. The model card's "Read more" links use it.
     */
    public ArrayList<FrequencyCounter.Result> frequency(String word, String url) {
        if (!InputValidator.searchWord(word)) {
            throw new IllegalArgumentException("not a valid word");
        }
        ArrayList<Page> scope = pagesAt(url);
        if (scope.isEmpty()) {
            throw new IllegalArgumentException("no crawled page with that url");
        }
        return FrequencyCounter.countAll(word.trim(), scope);
    }

    /**
     * Finding patterns with regex on one page, or on every page when the url is empty. The model
     * card's "Price notes" use it.
     */
    public LinkedHashMap<String, LinkedHashMap<String, Integer>> patterns(String url) {
        StringBuilder text = new StringBuilder();
        for (Page p : pagesAt(url)) {
            text.append(p.text).append('\n');
        }
        return PatternExtractor.summary(text.toString());
    }

    // the page with this url, or every page when the url is empty
    private ArrayList<Page> pagesAt(String url) {
        ArrayList<Page> found = new ArrayList<>();
        for (Page p : snapshot().pages()) {
            if (url == null || url.isBlank() || p.url.equals(url.trim())) {
                found.add(p);
            }
        }
        return found;
    }

    // ---------------- models ----------------

    /** Models tab: the prices of one provider and tier (both optional). */
    public ArrayList<ModelPrice> models(String provider, String tier) {
        return Catalog.models(snapshot().prices(), provider, tier);
    }

    /** Model card: every tier of one model. */
    public ArrayList<ModelPrice> card(String model) {
        return Catalog.card(snapshot().prices(), model);
    }

    /** Compare tab: the standard prices of up to 10 models. */
    public ArrayList<ModelPrice> compare(String[] models) {
        return Comparison.compare(snapshot().prices(), models);
    }

    /** Models tab, "free models". */
    public ArrayList<ModelPrice> freeModels() {
        return Catalog.freeModels(snapshot().prices());
    }

    /** Models tab, "price warnings". */
    public ArrayList<ModelPrice> warnings() {
        return Catalog.warnings(snapshot().prices());
    }

    // ---------------- cost calculator ----------------

    /**
     * Workload Cost Calculator: the cheapest models for a workload, cost formula plus heap
     * ({@link Recommender}).
     */
    public ArrayList<Recommender.Pick> recommend(Workload w, int howMany) {
        WorkloadParser.checkNotEmpty(w);
        return Recommender.recommend(snapshot().prices(), w, howMany);
    }

    // ---------------- about the data ----------------

    /** Data validation of the crawled prices: the prices that fail a sanity check. */
    public LinkedHashMap<String, ArrayList<String>> dataProblems() {
        return PriceChecks.problems(snapshot().prices());
    }

    /** Data quality of every provider. */
    public ArrayList<PriceChecks.Quality> quality() {
        return PriceChecks.quality(snapshot().prices(), snapshot().pages());
    }
}
