package tokentally.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tokentally.api.dto.PageLink;
import tokentally.api.dto.Stats;
import tokentally.app.Engine;
import tokentally.app.Snapshot;
import tokentally.model.Page;

/**
 * Header numbers and the insights tab: crawled pages, patterns, data check and a new crawl.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
@RestController
@RequestMapping("/api")
public class InsightsController {

    private final Engine engine;

    public InsightsController(Engine engine) {
        this.engine = engine;
    }

    @GetMapping("/stats")
    public Stats stats() {
        Snapshot snapshot = engine.snapshot();
        return new Stats(snapshot.prices().size(), snapshot.pages().size(), snapshot.index().words().size(),
            engine.searches().size());
    }

    @GetMapping("/pages")
    public ArrayList<PageLink> pages() {
        ArrayList<PageLink> out = new ArrayList<>();
        for (Page page : engine.snapshot().pages()) {
            out.add(new PageLink(page.provider, page.url, page.title));
        }
        return out;
    }

    @GetMapping("/patterns")
    public LinkedHashMap<String, LinkedHashMap<String, Integer>> patterns(@RequestParam(required = false) String url) {
        return engine.patterns(url);
    }

    @GetMapping("/problems")
    public LinkedHashMap<String, ArrayList<String>> problems() {
        return engine.dataProblems();
    }

    /** Data quality of every provider. */
    @GetMapping("/quality")
    public ArrayList<tokentally.validation.PriceChecks.Quality> quality() {
        return engine.quality();
    }

    /** Backend log lines after the given number, for the collapsed log at the bottom of the page. */
    @GetMapping("/log")
    public ArrayList<String> log(@RequestParam(defaultValue = "0") long after) {
        return engine.notesAfter(after);
    }

    /** Stops a running crawl before its next page. Not synchronized, so it works while the crawl runs. */
    @PostMapping("/crawl/stop")
    public String stopCrawl() {
        engine.stopCrawl();
        return "stopping";
    }

    /** One crawl at a time, Engine.recrawl is synchronized. Every page is also printed in the terminal of the server. */
    @PostMapping("/crawl")
    public ArrayList<String> crawl() throws Exception {
        return engine.recrawl(System.out::println);
    }
}
