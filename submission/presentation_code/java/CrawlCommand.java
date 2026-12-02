package tokentally.cli.commands;

import tokentally.cli.Menu;

/**
 * Menu option "crawl the live pages again": crawls the five pricing sites and switches to the
 * new data when the crawl is done.
 *
 * @author Aakriti Mainali
 * @author Abhinav Pandey
 * @author Khem Raj Adhikari
 * @author Nishan Giri
 * @author Shrijana Karki
 */
public class CrawlCommand {

    private final Menu menu;

    public CrawlCommand(Menu menu) {
        this.menu = menu;
    }

    public void crawl() throws Exception {
        System.out.println("crawling the five providers, this takes about a minute, every page shows up here ...");
        // the lines are printed while the crawl runs
        menu.engine().recrawl(System.out::println);
    }
}
