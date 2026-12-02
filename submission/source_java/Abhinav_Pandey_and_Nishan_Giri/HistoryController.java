package tokentally.api;

import java.util.ArrayList;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tokentally.app.Engine;
import tokentally.storage.PriceHistory;

/**
 * Price history tab.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final Engine engine;

    public HistoryController(Engine engine) {
        this.engine = engine;
    }

    /** Price changes. */
    @GetMapping("/changes")
    public ArrayList<PriceHistory.Change> changes() throws Exception {
        return engine.history().changes();
    }

    /** New models. */
    @GetMapping("/new")
    public ArrayList<PriceHistory.Entry> added() throws Exception {
        return engine.history().added();
    }

    @GetMapping
    public ArrayList<PriceHistory.Entry> ofModel(@RequestParam String model) throws Exception {
        return engine.history().of(model);
    }
}
