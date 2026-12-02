package tokentally.cli.commands;

import java.util.ArrayList;

import tokentally.app.Engine;
import tokentally.cli.Menu;
import tokentally.frequency.FrequencyCounter;

/**
 * Menu option "frequency count of a word": how often a word shows up on each page, counted with
 * Boyer-Moore and KMP, and how many characters each one compared.
 *
 * @author Abhinav Pandey
 */
public class FrequencyCommand {

    private final Menu menu;

    public FrequencyCommand(Menu menu) {
        this.menu = menu;
    }

    public void count() {
        Engine engine = menu.engine();
        String word = menu.ask("word");
        System.out.println("pages:");
        for (int i = 0; i < engine.snapshot().pages().size(); i++) {
            System.out.printf("%2d  %s%n", i + 1, engine.snapshot().pages().get(i).url);
        }
        String url = menu.pageUrl(menu.ask("page number (enter for all pages)"));
        ArrayList<FrequencyCounter.Result> list = engine.frequency(word, url);
        int total = 0;
        for (FrequencyCounter.Result r : list) {
            System.out.printf("%4d  %s  (boyer moore %d checks, kmp %d checks)%n",
                    r.boyerMoore, r.url, r.bmComparisons, r.kmpComparisons);
            total += r.boyerMoore;
        }
        System.out.println("\"" + word + "\" shows up " + total + " time(s)");
    }
}
