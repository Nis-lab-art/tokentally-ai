package tokentally.cli.commands;

import java.util.ArrayList;

import tokentally.cli.Menu;
import tokentally.searchfrequency.SearchFrequency;

/**
 * Menu option "top searches": the most searched words, counted and saved to a file.
 *
 * @author Khem Raj Adhikari
 */
public class SearchFrequencyCommand {

    private final Menu menu;

    public SearchFrequencyCommand(Menu menu) {
        this.menu = menu;
    }

    public void top() {
        ArrayList<SearchFrequency.SearchCount> top = menu.engine().searches().top(10);
        if (top.isEmpty()) {
            System.out.println("nothing searched yet");
        }
        for (SearchFrequency.SearchCount search : top) {
            System.out.printf("%4d  %s%n", search.count(), search.query());
        }
    }
}
