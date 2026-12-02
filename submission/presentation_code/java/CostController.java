package tokentally.api;

import java.util.ArrayList;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tokentally.api.dto.RecommendRequest;
import tokentally.app.Engine;
import tokentally.cost.Recommender;
import tokentally.cost.Workload;
import tokentally.cost.WorkloadParser;

/**
 * Workload cost calculator.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
@RestController
@RequestMapping("/api")
public class CostController {

    private final Engine engine;

    public CostController(Engine engine) {
        this.engine = engine;
    }

    @PostMapping("/recommend")
    public ArrayList<Recommender.Pick> recommend(@RequestBody RecommendRequest form) {
        Workload workload = WorkloadParser.parse(form.inputPerDay(), form.outputPerDay(), form.cachedPercent(),
            form.promptSize(), form.minContext(), form.budget(), form.batchOk(), form.skipFree(), form.provider());
        return engine.recommend(workload, 10);
    }
}
