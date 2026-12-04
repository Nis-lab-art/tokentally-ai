package tokentally.api;

import java.util.ArrayList;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tokentally.app.Engine;
import tokentally.model.ModelPrice;
import tokentally.validation.InputValidator;

/**
 * Compare tab: the standard prices of up to 10 models side by side.
 *
 * @author Aakriti Mainali
 */
@RestController
@RequestMapping("/api")
public class CompareController {

    private final Engine engine;

    public CompareController(Engine engine) {
        this.engine = engine;
    }

    @GetMapping("/compare")
    public ArrayList<ModelPrice> compare(@RequestParam String ids) {
        if (ids == null || ids.isBlank()) {
            throw new IllegalArgumentException("type at least one model name, separated by commas");
        }
        String[] list = ids.split(",");
        for (String id : list) {
            if (!InputValidator.modelName(id)) {
                throw new IllegalArgumentException("\"" + id.trim() + "\" is not a model id");
            }
        }
        return engine.compare(list);
    }
}
