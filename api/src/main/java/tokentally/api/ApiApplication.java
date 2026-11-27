package tokentally.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import tokentally.app.Engine;

/**
 * Starts the web app: the page on {@code /} and the JSON api on {@code /api}.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
@SpringBootApplication
public class ApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiApplication.class, args);
    }

    /**
     * The one engine every controller shares, loaded from the folder in {@code tokentally.data}.
     *
     * @throws IllegalStateException when the folder has no saved data, so the app does not start
     */
    @Bean
    public Engine engine(@Value("${tokentally.data}") String folder) throws Exception {
        Engine e = new Engine(folder);
        e.load();
        return e;
    }
}
