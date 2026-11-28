package tokentally.app;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import tokentally.catalog.Catalog;
import tokentally.cost.Recommender;
import tokentally.cost.Workload;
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
 * feature.
 *
 * @author Abhinav Pandey
 */
public class Engine {

    private final DataStore store;
    private final SearchFrequency searches;
    private final PriceHistory history;
    // the loaded data, swapped as a whole after a crawl so a request never sees half old, half new data
    private final AtomicReference<Snapshot> current = new AtomicReference<>();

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

    /** Crawl again without reporting while it runs. */
    public ArrayList<String> recrawl() throws Exception {
        return recrawl(line -> { });
    }

    /**
     * Crawl again, one crawl at a time. The old data stays in use until the new snapshot is ready.
     *
     * @param progress receives every crawled page and provider summary as it happens
     */
    public synchronized ArrayList<String> recrawl(Consumer<String> progress) throws Exception {
        ArrayList<String> log = CrawlAll.run(store, 20, progress);
        current.set(SnapshotBuilder.build(store.loadPrices(), store.loadPages()));
        return log;
    }

    public Snapshot snapshot() {
        Snapshot s = current.get();
        if (s == null) {
            throw new IllegalStateException("the data is not loaded yet");
        }
        return s;
    }

    public DataStore store() {
        return store;
    }

    public SearchFrequency searches() {
        return searches;
    }

    public PriceHistory history() {
        return history;
    }

    // ---------------- search ----------------

    public SearchService.SearchResult search(String query) {
        return snapshot().search().search(query, searches);
    }

    public ArrayList<String> complete(String prefix, int howMany) {
        if (prefix == null) {
            return new ArrayList<>();
        }
        return snapshot().completer().complete(prefix.trim().toLowerCase(), howMany);
    }

    public ArrayList<FrequencyCounter.Result> frequency(String word, String url) {
        if (!InputValidator.searchWord(word)) {
            throw new IllegalArgumentException("not a valid word");
        }
        ArrayList<Page> scope = new ArrayList<>();
        for (Page p : snapshot().pages()) {
            if (url == null || url.isBlank() || p.url.equals(url.trim())) {
                scope.add(p);
            }
        }
        if (scope.isEmpty()) {
            throw new IllegalArgumentException("no crawled page with that url");
        }
        return FrequencyCounter.countAll(word.trim(), scope);
    }

    public LinkedHashMap<String, LinkedHashMap<String, Integer>> patterns(String url) {
        StringBuilder text = new StringBuilder();
        for (Page p : snapshot().pages()) {
            if (url == null || url.isBlank() || p.url.equals(url.trim())) {
                text.append(p.text).append('\n');
            }
        }
        return PatternExtractor.summary(text.toString());
    }

    // ---------------- models ----------------

    public ArrayList<ModelPrice> models(String provider, String tier) {
        return Catalog.models(snapshot().prices(), provider, tier);
    }

    public ArrayList<ModelPrice> card(String model) {
        return Catalog.card(snapshot().prices(), model);
    }

    public ArrayList<ModelPrice> compare(String[] models) {
        return Catalog.compare(snapshot().prices(), models);
    }

    public ArrayList<ModelPrice> freeModels() {
        return Catalog.freeModels(snapshot().prices());
    }

    public ArrayList<ModelPrice> warnings() {
        return Catalog.warnings(snapshot().prices());
    }

    public ArrayList<Recommender.Pick> recommend(Workload w, int howMany) {
        if (w.inputPerDay + w.outputPerDay <= 0) {
            throw new IllegalArgumentException("enter some input or output tokens, a workload of zero costs nothing");
        }
        return Recommender.recommend(snapshot().prices(), w, howMany);
    }

    public LinkedHashMap<String, ArrayList<String>> dataProblems() {
        return PriceChecks.problems(snapshot().prices());
    }
}
