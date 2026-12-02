package tokentally.cli.commands;

import java.util.ArrayList;

import tokentally.cli.Menu;

/**
 * Menu option "word completion": the most used words and model ids that start with a prefix,
 * found with the trie and a heap.
 *
 * @author Aakriti Mainali
 */
public class CompletionCommand {

    private final Menu menu;

    public CompletionCommand(Menu menu) {
        this.menu = menu;
    }

    public void complete() {
        String prefix = menu.ask("start of a word");
        ArrayList<String> words = menu.engine().complete(prefix, 10);
        System.out.println(words.isEmpty() ? "no word starts with \"" + prefix + "\"" : String.join(", ", words));
    }
}
