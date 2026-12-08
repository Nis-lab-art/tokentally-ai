package tokentally.api;

import java.util.ArrayList;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tokentally.api.dto.TopSearch;
import tokentally.app.Engine;
import tokentally.frequency.FrequencyCounter;
import tokentally.index.Tokenizer;
import tokentally.search.SearchService;
import tokentally.searchfrequency.SearchFrequency;
import tokentally.spellcheck.SpellChecker;

/**
 * Search tab: search, word completion, frequency count and top searches.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
@RestController
@RequestMapping("/api")
public class SearchController {

    private final Engine engine;

    public SearchController(Engine engine) {
        this.engine = engine;
    }

    @GetMapping("/search")
    public SearchService.SearchResult search(@RequestParam String q) {
        return engine.search(q);
    }

    @GetMapping("/complete")
    public ArrayList<String> complete(@RequestParam String prefix) {
        return engine.complete(prefix, 8);
    }

    @GetMapping("/frequency")
    public ArrayList<FrequencyCounter.Result> frequency(@RequestParam String word, @RequestParam(required = false) String url) {
        return engine.frequency(word, url);
    }

    /**
     * The most searched queries, most first.
     *
     * @param known true to skip queries with a word that is not on the pricing pages (typos), for
     *              the popular searches under the search box
     */
    @GetMapping("/top-searches")
    public ArrayList<TopSearch> topSearches(@RequestParam(defaultValue = "false") boolean known) {
        SpellChecker spell = engine.snapshot().spell();
        ArrayList<TopSearch> out = new ArrayList<>();
        for (SearchFrequency.SearchCount search : engine.searches().top(known ? 50 : 10)) {
            if (known && !allKnown(spell, search.query())) {
                continue;
            }
            out.add(new TopSearch(search.query(), search.count()));
            if (out.size() == 10) {
                break;
            }
        }
        return out;
    }

    private static boolean allKnown(SpellChecker spell, String query) {
        ArrayList<String> words = Tokenizer.words(query);
        for (String word : words) {
            if (Tokenizer.hasLetter(word) && !spell.isKnown(word)) {
                return false;
            }
        }
        return !words.isEmpty();
    }
}
