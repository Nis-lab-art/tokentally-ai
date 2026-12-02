package tokentally.cli.commands;

import tokentally.cli.Menu;
import tokentally.index.InvertedIndex;
import tokentally.validation.InputValidator;

/**
 * Menu option "inverted index lookup of a word": the pages a word is on, how often, and its
 * first positions on each page.
 *
 * @author Abhinav Pandey
 */
public class IndexCommand {

    private final Menu menu;

    public IndexCommand(Menu menu) {
        this.menu = menu;
    }

    public void lookup() {
        String word = menu.ask("word to look up").toLowerCase();
        if (!InputValidator.searchWord(word)) {
            throw new IllegalArgumentException("use letters, digits, dots and dashes only (max 60 chars)");
        }
        InvertedIndex index = menu.engine().snapshot().index();
        var postings = index.postings(word);
        if (postings.isEmpty()) {
            System.out.println("\"" + word + "\" is on no page");
            return;
        }
        System.out.println("\"" + word + "\" is on " + postings.size() + " page(s), " + index.total(word) + " time(s) in all");
        postings.entrySet().stream()
            .sorted((a, b) -> b.getValue().size() - a.getValue().size())
            .limit(8)
            .forEach(e -> System.out.printf("   %4d  %s  first positions %s%n", e.getValue().size(), e.getKey(),
                e.getValue().subList(0, Math.min(5, e.getValue().size()))));
    }
}
