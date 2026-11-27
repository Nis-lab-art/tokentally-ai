package tokentally.api;

import java.util.ArrayList;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tokentally.app.Engine;
import tokentally.demo.ErrorDemo;
import tokentally.demo.Experiments;

// owner: Abhinav Pandey, Nishan Giri
// error handling and experiments tabs. synchronized so the timings are not run twice at once
@RestController
@RequestMapping("/api")
public class DemoController {

    private final Engine engine;

    public DemoController(Engine engine) {
        this.engine = engine;
    }

    // bad input cases
    @GetMapping("/error-demo")
    public synchronized ArrayList<ErrorDemo.Case> errorDemo() {
        return ErrorDemo.run(engine);
    }

    // timing experiments
    @GetMapping("/experiments")
    public synchronized ArrayList<Experiments.Row> experiments() {
        return Experiments.run(engine);
    }
}
