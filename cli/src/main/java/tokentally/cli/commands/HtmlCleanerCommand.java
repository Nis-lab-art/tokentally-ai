package tokentally.cli.commands;

import tokentally.cli.Menu;
import tokentally.parser.HtmlCleaner;

/**
 * Menu option "clean a piece of html": shows the title and the plain text the cleaner keeps.
 *
 * @author Khem Raj Adhikari
 */
public class HtmlCleanerCommand {

    private final Menu menu;

    public HtmlCleanerCommand(Menu menu) {
        this.menu = menu;
    }

    public void clean() {
        String html = menu.ask("html (one line)");
        if (html.isBlank()) {
            throw new IllegalArgumentException("type or paste some html");
        }
        System.out.println("title: " + HtmlCleaner.title(html));
        System.out.println("text : " + HtmlCleaner.text(html).replace('\n', ' '));
    }
}
