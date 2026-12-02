package tokentally;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.stream.Stream;

import tokentally.app.Engine;
import tokentally.app.Snapshot;
import tokentally.cost.CostCalculator;
import tokentally.cost.Recommender;
import tokentally.cost.Workload;
import tokentally.cost.WorkloadParser;
import tokentally.crawler.CrawlAll;
import tokentally.crawler.RobotsTxtChecker;
import tokentally.crawler.WebCrawler;
import tokentally.demo.ErrorDemo;
import tokentally.demo.Experiments;
import tokentally.frequency.FrequencyCounter;
import tokentally.model.ModelPrice;
import tokentally.ranking.PageRanker;
import tokentally.search.SearchService;
import tokentally.spellcheck.SpellChecker;
import tokentally.storage.DataStore;
import tokentally.validation.InputValidator;

/**
 * The build check: loads the saved data and calls every feature once. It prints
 * {@code build check passed}, or the feature that failed and exits with code 1. It works offline
 * and never crawls. It runs on a copy of the data folder, so the saved searches are not changed.
 *
 * @author Shrijana Karki
 */
public final class BuildCheck {

    private BuildCheck() {
    }

    /** One feature to check. It throws when something is wrong. */
    private interface Step {
        void run() throws Exception;
    }

    /**
     * Runs the check.
     *
     * @param args the data folder, {@code ../data} when not given
     * @throws Exception when the data folder cannot be copied
     */
    public static void main(String[] args) throws Exception {
        Path saved = Path.of(args.length > 0 ? args[0] : "../data").toAbsolutePath().normalize();
        if (!new DataStore(saved.toString()).hasData()) {
            fail("saved data", new IllegalStateException("no saved data in " + saved));
        }
        Path copy = copyFolder(saved);
        Engine engine = new Engine(copy.toString());

        step("load saved data", () -> {
            engine.load();
            require(engine.snapshot().pages().size() >= 40, "fewer than 40 saved pages");
        });
        step("web crawler (robots.txt and links)", () -> {
            ArrayList<String[]> rules = RobotsTxtChecker.parse("User-agent: *\nDisallow: /api/\n");
            require(!RobotsTxtChecker.allowedByRules(rules, "/api/keys"), "a disallowed path was allowed");
            require(RobotsTxtChecker.allowedByRules(rules, "/docs/pricing"), "an allowed path was refused");
            require(WebCrawler.normalize("https://Docs.X.ai/pricing/#text").equals("https://docs.x.ai/pricing"),
                    "url not normalized");
            require(WebCrawler.links("<a href=\"/models/a\">a</a>", "https://site.com/docs")
                    .contains("https://site.com/models/a"), "link not found");
        });
        step("html parsers (five providers)", () -> {
            ArrayList<ModelPrice> prices = CrawlAll.parseSaved(engine.store());
            for (String provider : new String[] {"openai", "gemini", "anthropic", "zai", "xai"}) {
                int found = 0;
                for (ModelPrice price : prices) {
                    if (price.provider.equals(provider)) {
                        found++;
                    }
                }
                require(found >= 10, provider + " has only " + found + " prices");
            }
        });
        step("inverted index", () -> {
            Snapshot snapshot = engine.snapshot();
            require(snapshot.index().words().size() > 1000, "index has too few words");
            require(!snapshot.index().phrase("context window").isEmpty(), "phrase search found nothing");
        });
        step("frequency count (kmp and boyer moore)", () -> {
            int boyerMoore = 0;
            int kmp = 0;
            for (FrequencyCounter.Result page : engine.frequency("pricing", null)) {
                boyerMoore += page.boyerMoore;
                kmp += page.kmp;
            }
            require(boyerMoore > 0 && boyerMoore == kmp, "boyer moore " + boyerMoore + " and kmp " + kmp + " differ");
        });
        step("spell checking", () -> {
            ArrayList<SpellChecker.Suggestion> suggestions = engine.snapshot().spell().suggest("gemnii", 3);
            require(!suggestions.isEmpty() && suggestions.get(0).word.equals("gemini"), "gemnii did not suggest gemini");
        });
        step("word completion", () -> {
            require(engine.complete("claude-op", 5).contains("claude-opus-5-5"), "claude-op did not complete");
        });
        step("page ranking and search frequency", () -> {
            int before = engine.searches().count("batch pricing");
            SearchService.SearchResult result = engine.search("batch pricing");
            require(result.timesSearched == before + 1, "search was not counted");
            ArrayList<PageRanker.Result> pages = result.pages;
            require(!pages.isEmpty(), "no ranked pages");
            for (int i = 1; i < pages.size(); i++) {
                require(pages.get(i - 1).score >= pages.get(i).score, "pages not in score order");
            }
        });
        step("data validation", () -> {
            require(InputValidator.tokens("2M") == 2_000_000 && InputValidator.tokens("abc") == -1, "token amounts");
            for (ModelPrice price : engine.snapshot().prices()) {
                require(InputValidator.problems(price).isEmpty(), price.model + " fails the price checks");
            }
            engine.dataProblems();
        });
        step("finding patterns", () -> {
            LinkedHashMap<String, LinkedHashMap<String, Integer>> found = engine.patterns(null);
            require(!found.get("prices").isEmpty() && !found.get("model ids").isEmpty(), "no prices or model ids found");
        });
        step("workload cost calculator", () -> {
            ModelPrice price = new ModelPrice("p", "m", "standard");
            price.input = 2;
            price.cachedInput = 0.5;
            price.output = 6;
            Workload workload = WorkloadParser.parse("2M", "500K", "", "", "", "", "true", "", "");
            // hand check: 30 days of 2M input at $2 and 0.5M output at $6 is $210
            require(Math.abs(CostCalculator.monthly(price, workload).total - 210) < 1e-6, "monthly cost is not 210");
            // a request bigger than a model's context window rules that model out, minimum context or not
            Workload bigRequest = WorkloadParser.parse("2M", "500K", "", "250K", "", "", "", "", "");
            for (Recommender.Pick pick : engine.recommend(bigRequest, 1000)) {
                require(pick.price.contextWindow <= 0 || pick.price.contextWindow >= 250_000,
                        pick.price.model + " cannot hold a 250K request");
            }
            ArrayList<Recommender.Pick> picks = engine.recommend(workload, 5);
            require(picks.size() == 5, "fewer than five picks");
            for (int i = 1; i < picks.size(); i++) {
                require(picks.get(i - 1).cost.total <= picks.get(i).cost.total, "picks not cheapest first");
            }
            try {
                WorkloadParser.parse("lots", "", "", "", "", "", "", "", "");
                require(false, "bad input tokens were accepted");
            } catch (WorkloadParser.FieldProblem problem) {
                require(problem.field.equals("inputPerDay"), "wrong field " + problem.field);
            }
        });
        step("catalog (model card, compare, free models, warnings)", () -> {
            require(engine.card("claude-opus-5-5").get(0).contextWindow == 1_000_000, "model card context window");
            require(engine.compare(new String[] {"claude-opus-5-5", "grok-4.7"}).size() >= 2, "compare");
            engine.freeModels();
            engine.warnings();
            require(!engine.models("openai", "").isEmpty(), "no openai models");
        });
        step("provider csv files, combine and data quality", () -> {
            // same columns for every provider, a file with other columns is refused
            Path dir = Files.createTempDirectory("combine");
            DataStore store = new DataStore(dir.toString());
            ArrayList<tokentally.model.ModelPrice> one = new ArrayList<>(engine.models("openai", "standard").subList(0, 1));
            ArrayList<tokentally.model.ModelPrice> two = new ArrayList<>(engine.models("xai", "standard").subList(0, 1));
            store.savePricesFor("openai", one);
            store.savePricesFor("xai", two);
            require(store.combine().size() == 2 && store.loadPrices().size() == 2, "two provider files did not combine");
            Files.writeString(dir.resolve("prices").resolve("zai.csv"), "model,price\nglm,1\n");
            boolean refused = false;
            try {
                store.combine();
            } catch (java.io.IOException e) {
                refused = e.getMessage().contains("schema");
            }
            require(refused, "a csv with other columns was not refused");
            require(engine.quality().size() == 5, "no quality line for every provider");
            engine.search("gemnii");
            require(!engine.notesAfter(0).isEmpty(), "the backend log is empty");
        });
        step("price history", () -> {
            require(!engine.history().load().isEmpty(), "price history is empty");
        });
        step("error handling demo", () -> {
            ArrayList<ErrorDemo.Case> cases = ErrorDemo.run(engine);
            ArrayList<ErrorDemo.Case> crashed = ErrorDemo.crashed(cases);
            require(crashed.isEmpty(), crashed.size() + " cases crashed, first: "
                    + (crashed.isEmpty() ? "" : crashed.get(0).feature + " / " + crashed.get(0).scenario));
        });
        step("experiments", () -> {
            require(Experiments.run(engine).size() >= 10, "fewer than 10 experiments");
        });

        System.out.println("build check passed");
    }

    private static void step(String feature, Step check) {
        try {
            check.run();
        } catch (Exception | AssertionError problem) {
            fail(feature, problem);
        }
        System.out.println("ok   " + feature);
    }

    private static void require(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError(what);
        }
    }

    private static void fail(String feature, Throwable problem) {
        System.out.println("build check failed: " + feature + ": " + problem.getMessage());
        System.exit(1);
    }

    // copies the data folder to a temp folder so searches are saved there, not in data/
    private static Path copyFolder(Path saved) throws Exception {
        Path copy = Files.createTempDirectory("tokentally-check");
        try (Stream<Path> files = Files.walk(saved)) {
            for (Path file : files.toList()) {
                Path target = copy.resolve(saved.relativize(file).toString());
                if (Files.isDirectory(file)) {
                    Files.createDirectories(target);
                } else {
                    Files.copy(file, target);
                }
            }
        }
        return copy;
    }
}
