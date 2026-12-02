package tokentally.cli.commands;

import java.util.ArrayList;

import tokentally.app.Snapshot;
import tokentally.cli.Menu;
import tokentally.spellcheck.SpellChecker;
import tokentally.validation.InputValidator;

/**
 * Menu option "spell check a word": tells whether a word is in the pages, or suggests the
 * closest known words by edit distance.
 *
 * @author Nishan Giri
 */
public class SpellCheckCommand {

    private final Menu menu;

    public SpellCheckCommand(Menu menu) {
        this.menu = menu;
    }

    public void check() {
        String word = menu.ask("word to check");
        if (!InputValidator.searchWord(word)) {
            throw new IllegalArgumentException("use letters, digits, dots and dashes only (max 60 chars)");
        }
        Snapshot snapshot = menu.engine().snapshot();
        if (snapshot.spell().isKnown(word)) {
            System.out.println("\"" + word + "\" is spelled right, it is in the pages " + snapshot.index().total(word.toLowerCase()) + " time(s)");
            return;
        }
        ArrayList<SpellChecker.Suggestion> s = snapshot.spell().suggest(word, 5);
        if (s.isEmpty()) {
            System.out.println("\"" + word + "\" is not in the pages and nothing is within 2 edits of it");
        }
        for (SpellChecker.Suggestion x : s) {
            System.out.printf("   %-30s %d edit(s)  seen %d time(s)%n", x.word, x.distance, x.frequency);
        }
    }
}
