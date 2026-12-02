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
    // backend log: what each request did and how the result was worked out, shown on the web page
    private final java.util.ArrayDeque<String> notes = new java.util.ArrayDeque<>();
    private long noteCount;
    private volatile boolean stopCrawl;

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
        stopCrawl = false;
        note("crawl started: 5 providers, at most 20 pages each, depth 2, 400 ms between pages");
        ArrayList<String> log = CrawlAll.run(store, 20, line -> {
            progress.accept(line);
            note("crawl: " + line);
        }, () -> stopCrawl);
        current.set(SnapshotBuilder.build(store.loadPrices(), store.loadPages()));
        note((stopCrawl ? "crawl stopped, " : "crawl finished, ") + snapshot().prices().size() + " prices loaded");
        stopCrawl = false;
        return log;
    }

    /** Asks a running crawl to stop before its next page. Pages already saved stay. */
    public void stopCrawl() {
        stopCrawl = true;
        note("stop asked, the crawl ends before its next page");
    }

    /** Adds one line to the backend log. */
    public void note(String line) {
        // own lock, not the engine's, so notes still work while a crawl holds the engine
        synchronized (notes) {
            addNote(line);
        }
    }

    private void addNote(String line) {
        noteCount++;
        notes.addLast(noteCount + "|" + java.time.LocalTime.now().withNano(0) + "|" + line);
        while (notes.size() > 400) {
            notes.removeFirst();
        }
    }

    /** Log lines after the given number, each as number|time|text. */
    public ArrayList<String> notesAfter(long after) {
        ArrayList<String> out = new ArrayList<>();
        synchronized (notes) {
            for (String n : notes) {
                if (Long.parseLong(n.substring(0, n.indexOf('|'))) > after) {
                    out.add(n);
                }
            }
        }
        return out;
    }

    /** Data quality of every provider. */
    public ArrayList<PriceChecks.Quality> quality() {
        return PriceChecks.quality(snapshot().prices(), snapshot().pages());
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
        SearchService.SearchResult r;
        try {
            r = snapshot().search().search(query, searches);
        } catch (IllegalArgumentException e) {
            note("search \"" + query + "\" refused by the input regex: " + e.getMessage());
            throw e;
        }
        note("search \"" + r.query + "\": searched " + r.timesSearched + " time(s), counted in the search frequency hash map");
        for (String w : r.unknownWords) {
            StringBuilder s = new StringBuilder();
            for (var x : r.suggestions.get(w)) {
                s.append(' ').append(x.word).append(" (distance ").append(x.distance).append(", seen ").append(x.frequency).append(')');
            }
            note("  spell check: \"" + w + "\" is not in the vocabulary, edit distance <= 2 gives" + (s.length() == 0 ? " nothing" : s));
        }
        String used = r.searchedInstead.isEmpty() ? r.query : r.searchedInstead;
        if (!r.searchedInstead.isEmpty()) {
            note("  no page had the typed words, searched again with \"" + used + "\"");
        }
        var index = snapshot().index();
        for (String w : tokentally.index.Tokenizer.words(used)) {
            note("  inverted index: \"" + w + "\" is on " + index.postings(w).size() + " page(s), " + index.total(w) + " time(s) in all");
        }
        note("  page ranking: score = keyword hits on the page, max heap, top " + r.pages.size() + " taken");
        int rank = 1;
        for (var p : r.pages) {
            if (rank > 5) {
                break;
            }
            StringBuilder parts = new StringBuilder();
            for (String w : tokentally.index.Tokenizer.words(used)) {
                parts.append(parts.length() == 0 ? "" : " + ").append(w).append(' ').append(index.count(w, p.url));
            }
            note("    " + rank++ + ". score " + p.score + " = " + parts + ", " + p.keywordsFound + " keyword(s)  " + p.url);
        }
        return r;
    }

    public ArrayList<String> complete(String prefix, int howMany) {
        if (prefix == null) {
            return new ArrayList<>();
        }
        ArrayList<String> words = snapshot().completer().complete(prefix.trim().toLowerCase(), howMany);
        note("word completion \"" + prefix.trim() + "\": walked the trie, heap gave " + words.size() + " word(s) " + words);
        return words;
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
        ArrayList<FrequencyCounter.Result> found = FrequencyCounter.countAll(word.trim(), scope);
        for (FrequencyCounter.Result f : found) {
            note("frequency \"" + word.trim() + "\" on " + f.url + ": Boyer-Moore " + f.boyerMoore + " (" + f.bmComparisons
                + " chars compared), KMP " + f.kmp + " (" + f.kmpComparisons + " chars compared)");
        }
        if (found.isEmpty()) {
            note("frequency \"" + word.trim() + "\": 0 on " + scope.size() + " page(s)");
        }
        return found;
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
        ArrayList<ModelPrice> found = Catalog.compare(snapshot().prices(), models);
        note("compare " + models.length + " name(s): " + found.size() + " standard price(s) found");
        return found;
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
        ArrayList<Recommender.Pick> picks = Recommender.recommend(snapshot().prices(), w, howMany);
        note("cost calculator: " + w.inputPerDay + " input and " + w.outputPerDay + " output tokens a day, "
            + Math.round(w.cachedShare * 100) + "% cached, " + w.days + " days, batch " + (w.batchOk ? "ok" : "no")
            + (w.provider.isEmpty() ? "" : ", only " + w.provider) + (w.budget >= 0 ? ", budget $" + w.budget : "")
            + (w.minContext > 0 ? ", context at least " + w.minContext : "") + (w.skipFree ? ", free hidden" : ""));
        note("  checked " + snapshot().prices().size() + " prices, cheapest tier per model, min heap gave " + picks.size() + " pick(s)");
        double cached = w.inputPerDay * w.cachedShare;
        int shown = 0;
        for (Recommender.Pick p : picks) {
            if (shown++ == 3) {
                break;
            }
            double cachedPrice = cached > 0 ? p.cost.cached * 1_000_000 / (w.days * cached) : 0;
            note(String.format("  %d. %s %s: %d days x (%.0f x $%s + %.0f x $%s + %d x $%s) / 1M = $%.2f (input $%.2f, cached $%.2f, output $%.2f)%s",
                shown, p.price.model, p.price.tier, w.days, w.inputPerDay - cached, ModelPrice.money(p.price.input).replace("$", "").replace("free", "0"),
                cached, ModelPrice.money(cachedPrice).replace("$", "").replace("free", "0"), w.outputPerDay, ModelPrice.money(p.price.output).replace("$", "").replace("free", "0"), p.cost.total,
                p.cost.input, p.cost.cached, p.cost.output, p.cost.longPrices ? ", long context prices" : ""));
        }
        return picks;
    }

    public LinkedHashMap<String, ArrayList<String>> dataProblems() {
        return PriceChecks.problems(snapshot().prices());
    }
}
