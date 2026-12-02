package tokentally.cli.commands;

import java.util.ArrayList;

import tokentally.cli.Menu;
import tokentally.ranking.PageRanker;
import tokentally.search.SearchService;
import tokentally.spellcheck.SpellChecker;

/**
 * Menu option "search pages and models": spell suggestions, pages ranked by keyword count,
 * exact phrase hits and matching models.
 *
 * @author Aakriti Mainali
 * @author Abhinav Pandey
 * @author Khem Raj Adhikari
 * @author Nishan Giri
 * @author Shrijana Karki
 */
public class SearchCommand {

    private final Menu menu;

    public SearchCommand(Menu menu) {
        this.menu = menu;
    }

    public void search() {
        SearchService.SearchResult r = menu.engine().search(menu.ask("search for"));
        System.out.println("searched " + r.timesSearched + " time(s) so far");
        for (String w : r.unknownWords) {
            ArrayList<SpellChecker.Suggestion> s = r.suggestions.get(w);
            if (s.isEmpty()) {
                System.out.println("\"" + w + "\" is not in the pages and nothing is close to it");
            } else {
                StringBuilder line = new StringBuilder("\"" + w + "\" not found. did you mean:");
                for (SpellChecker.Suggestion x : s) {
                    line.append(' ').append(x.word);
                }
                System.out.println(line);
            }
        }
        if (!r.searchedInstead.isEmpty()) {
            System.out.println("showing results for \"" + r.searchedInstead + "\"");
        }
        if (!r.models.isEmpty()) {
            System.out.println("models:");
            Menu.printPrices(r.models);
        }
        if (r.pages.isEmpty()) {
            System.out.println("no page has these words");
        } else {
            System.out.println("pages ranked by how often the words show up:");
            int rank = 1;
            for (PageRanker.Result p : r.pages) {
                System.out.printf("%2d. %-4d %s (%d keyword(s))%n", rank++, p.score, p.url, p.keywordsFound);
            }
        }
        if (!r.phraseHits.isEmpty()) {
            System.out.println("exact phrase found in:");
            r.phraseHits.forEach((url, n) -> System.out.println("   " + n + "  " + url));
        }
    }
}
