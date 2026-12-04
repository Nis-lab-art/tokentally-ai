package tokentally.cli;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import tokentally.app.Engine;
import tokentally.cli.commands.CatalogCommand;
import tokentally.cli.commands.CompareCommand;
import tokentally.cli.commands.CompletionCommand;
import tokentally.cli.commands.CostCommand;
import tokentally.cli.commands.CrawlCommand;
import tokentally.cli.commands.DemoCommand;
import tokentally.cli.commands.FrequencyCommand;
import tokentally.cli.commands.HistoryCommand;
import tokentally.cli.commands.HtmlCleanerCommand;
import tokentally.cli.commands.IndexCommand;
import tokentally.cli.commands.PatternsCommand;
import tokentally.cli.commands.SearchCommand;
import tokentally.cli.commands.SearchFrequencyCommand;
import tokentally.cli.commands.SpellCheckCommand;
import tokentally.cli.commands.ValidationCommand;
import tokentally.model.ModelPrice;
import tokentally.validation.InputValidator;

/**
 * The command line menu. It loads the saved data, shows the numbered options and hands each
 * choice to the command class of that feature (package {@code tokentally.cli.commands}).
 *
 * <p>Start it with the data folder and, optionally, a member name to show only that member's
 * options: {@code ./run.sh cli nishan}.
 *
 * @author Aakriti Mainali
 */
public class Menu {

    /** Something a menu option does. */
    public interface Action {
        void run() throws Exception;
    }

    /** One numbered option: its text, the member it belongs to ("all" when shared) and what it does. */
    public record Option(String label, String owner, Action action) {
    }

    private final Engine engine;
    private final String member; // show one member only
    private final Scanner in = new Scanner(System.in);
    private final List<Option> options;

    public Menu(Engine engine, String member) {
        this.engine = engine;
        this.member = member == null ? "" : member.trim().toLowerCase();

        SearchCommand search = new SearchCommand(this);
        CatalogCommand catalog = new CatalogCommand(this);
        ValidationCommand validation = new ValidationCommand(this);
        DemoCommand demo = new DemoCommand(this);
        options = List.of(
            new Option("search pages and models", "all", search::search),
            new Option("word completion", "Aakriti", new CompletionCommand(this)::complete),
            new Option("frequency count of a word", "Abhinav", new FrequencyCommand(this)::count),
            new Option("top searches", "Khem Raj", new SearchFrequencyCommand(this)::top),
            new Option("list models", "Abhinav", catalog::listModels),
            new Option("compare models side by side", "Aakriti", new CompareCommand(this)::compare),
            new Option("model card", "Abhinav", catalog::card),
            new Option("workload cost calculator", "Nishan", new CostCommand(this)::calculate),
            new Option("free models and price warnings", "Abhinav", catalog::freeAndWarnings),
            new Option("find patterns in the pages", "Aakriti", new PatternsCommand(this)::find),
            new Option("check the crawled data", "Shrijana", validation::checkData),
            new Option("crawl the live pages again", "all", new CrawlCommand(this)::crawl),
            new Option("price history and changes", "Khem Raj", new HistoryCommand(this)::show),
            new Option("spell check a word", "Nishan", new SpellCheckCommand(this)::check),
            new Option("inverted index lookup of a word", "Abhinav", new IndexCommand(this)::lookup),
            new Option("check an input with the regex validator", "Shrijana", validation::checkInput),
            new Option("clean a piece of html", "Khem Raj", new HtmlCleanerCommand(this)::clean),
            new Option("error handling demo (bad inputs on every feature)", "all", demo::errorDemo),
            new Option("experiments (measured times on the real data)", "all", demo::experiments),
            new Option("what if I ... (pick a situation, see how it is handled)", "all", demo::whatIf),
            new Option("exit", "", () -> { })
        );
    }

    /**
     * Starts the menu.
     *
     * @param args the data folder (default {@code ../data}) and an optional member name
     */
    public static void main(String[] args) {
        String folder = args.length > 0 ? args[0] : "../data";
        Engine engine = new Engine(folder);
        try {
            System.out.println("loading data from " + folder + " ...");
            engine.load();
        } catch (Exception e) {
            System.out.println("could not load the data: " + e.getMessage());
            return;
        }
        System.out.println("TokenTally AI  |  " + engine.snapshot().prices().size() + " model prices  |  "
                + engine.snapshot().pages().size() + " pages  |  " + engine.snapshot().index().words().size() + " words");
        // optional member name
        new Menu(engine, args.length > 1 ? args[1] : "").loop();
    }

    void loop() {
        while (true) {
            System.out.println();
            for (int i = 0; i < options.size(); i++) {
                String owner = options.get(i).owner();
                if (!member.isEmpty() && !owner.isEmpty() && !owner.equals("all") && !owner.toLowerCase().contains(member)) {
                    continue; // hide others
                }
                System.out.printf("%2d  %-52s %s%n", i + 1, options.get(i).label(), owner.isEmpty() ? "" : "(" + owner + ")");
            }
            if (!in.hasNextLine()) {
                return; // no more input
            }
            int choice = InputValidator.choice(ask("choose"), options.size());
            if (choice == -1) {
                System.out.println("type a number from 1 to " + options.size());
                continue;
            }
            if (choice == options.size()) {
                System.out.println("bye");
                return;
            }
            try {
                options.get(choice - 1).action().run();
            } catch (IllegalArgumentException e) {
                System.out.println("input problem: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("something went wrong: " + e.getMessage());
            }
        }
    }

    // ---------------- shared by the commands ----------------

    public Engine engine() {
        return engine;
    }

    /** The member whose options are shown, or empty for everyone. */
    public String member() {
        return member;
    }

    /** Prints the label, reads one line and returns it trimmed (empty when there is no more input). */
    public String ask(String label) {
        System.out.print(label + ": ");
        return in.hasNextLine() ? in.nextLine().trim() : "";
    }

    /**
     * Turns a page number typed by the user into the url of that crawled page.
     *
     * @return the url, or {@code null} when the text is empty (all pages)
     * @throws IllegalArgumentException when there is no page with that number
     */
    public String pageUrl(String pick) {
        if (pick.isBlank()) {
            return null;
        }
        int n = InputValidator.choice(pick, engine.snapshot().pages().size());
        if (n == -1) {
            throw new IllegalArgumentException("no page " + pick);
        }
        return engine.snapshot().pages().get(n - 1).url;
    }

    /** A token amount the way the menu shows it: 128K, 1.05M or "not listed". */
    public static String size(long n) {
        if (n < 0) {
            return "not listed";
        }
        if (n >= 1_000_000) {
            return (Math.round(n / 10_000.0) / 100.0) + "M";
        }
        return (n / 1000) + "K";
    }

    /** Prints model prices as a table. */
    public static void printPrices(ArrayList<ModelPrice> list) {
        System.out.printf("   %-34s %-10s %-11s %9s %9s %9s %9s%n", "model", "provider", "tier", "input", "cached", "output", "context");
        for (ModelPrice p : list) {
            System.out.printf("   %-34s %-10s %-11s %9s %9s %9s %9s%n", p.model, p.provider, p.tier,
                    ModelPrice.money(p.input), ModelPrice.money(p.cachedInput), ModelPrice.money(p.output),
                    p.contextWindow > 0 ? size(p.contextWindow) : "-");
        }
    }
}
