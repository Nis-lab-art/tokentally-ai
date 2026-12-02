package tokentally.cli.commands;

import tokentally.cli.Menu;

/**
 * Menu option "find patterns in the pages": prices, context sizes, dated prices, long context
 * limits, model ids and free offers found with regex.
 *
 * @author Aakriti Mainali
 */
public class PatternsCommand {

    private final Menu menu;

    public PatternsCommand(Menu menu) {
        this.menu = menu;
    }

    public void find() {
        String url = menu.pageUrl(menu.ask("page number from option 3's list (enter for all pages)"));
        menu.engine().patterns(url).forEach((kind, found) -> {
            System.out.println(kind + " (" + found.size() + " different):");
            int shown = 0;
            for (var e : found.entrySet()) {
                if (shown++ == 12) {
                    System.out.println("   ...");
                    break;
                }
                System.out.println("   " + e.getValue() + "x  " + e.getKey());
            }
        });
    }
}
