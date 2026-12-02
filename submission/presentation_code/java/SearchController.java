package tokentally.api;

import java.util.ArrayList;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tokentally.api.dto.TopSearch;
import tokentally.app.Engine;
import tokentally.frequency.FrequencyCounter;
import tokentally.search.SearchService;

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

    @GetMapping("/top-searches")
    public ArrayList<TopSearch> topSearches() {
        ArrayList<TopSearch> out = new ArrayList<>();
        for (Object[] top : engine.searches().top(10)) {
            out.add(new TopSearch((String) top[0], (Integer) top[1]));
        }
        return out;
    }
}
