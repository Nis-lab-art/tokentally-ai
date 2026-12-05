package tokentally.api;

import java.util.ArrayList;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tokentally.app.Engine;
import tokentally.model.ModelPrice;
import tokentally.validation.InputValidator;

/**
 * Models tab: model list, model card, free models and price warnings.
 *
 * @author Abhinav Pandey
 */
@RestController
@RequestMapping("/api")
public class CatalogController {

    private final Engine engine;

    public CatalogController(Engine engine) {
        this.engine = engine;
    }

    @GetMapping("/models")
    public ArrayList<ModelPrice> models(@RequestParam(required = false) String provider, @RequestParam(required = false) String tier) {
        return engine.models(provider, tier);
    }

    @GetMapping("/models/{id}")
    public ArrayList<ModelPrice> card(@PathVariable String id) {
        if (!InputValidator.modelName(id)) {
            throw new IllegalArgumentException("not a model id");
        }
        return engine.card(id);
    }

    @GetMapping("/free")
    public ArrayList<ModelPrice> free() {
        return engine.freeModels();
    }

    @GetMapping("/warnings")
    public ArrayList<ModelPrice> warnings() {
        return engine.warnings();
    }
}
