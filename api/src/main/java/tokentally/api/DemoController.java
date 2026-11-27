package tokentally.api;

import java.util.ArrayList;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tokentally.app.Engine;
import tokentally.demo.ErrorDemo;
import tokentally.demo.Experiments;

/**
 * Error handling and experiments tabs. The methods are synchronized so the timings are not run
 * twice at once.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
@RestController
@RequestMapping("/api")
public class DemoController {

    private final Engine engine;

    public DemoController(Engine engine) {
        this.engine = engine;
    }

    /** Bad input cases. */
    @GetMapping("/error-demo")
    public synchronized ArrayList<ErrorDemo.Case> errorDemo() {
        return ErrorDemo.run(engine);
    }

    /** Timing experiments. */
    @GetMapping("/experiments")
    public synchronized ArrayList<Experiments.Row> experiments() {
        return Experiments.run(engine);
    }
}
