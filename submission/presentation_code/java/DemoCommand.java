package tokentally.cli.commands;

import java.util.ArrayList;

import tokentally.cli.Menu;
import tokentally.demo.ErrorDemo;
import tokentally.demo.Experiments;
import tokentally.validation.InputValidator;

/**
 * Menu options for the demo: the error handling cases, the measured experiments, and "what if
 * I ..." to look at one case. With a member name only that member's cases are shown.
 *
 * @author Aakriti Mainali
 * @author Abhinav Pandey
 * @author Khem Raj Adhikari
 * @author Nishan Giri
 * @author Shrijana Karki
 */
public class DemoCommand {

    private final Menu menu;

    public DemoCommand(Menu menu) {
        this.menu = menu;
    }

    public void errorDemo() {
        String member = menu.member();
        System.out.println("running bad, odd and extreme inputs through every feature ...");
        var cases = ErrorDemo.run(menu.engine());
        String last = "";
        for (ErrorDemo.Case c : cases) {
            if (!member.isEmpty() && !c.member.toLowerCase().contains(member) && !c.member.equals("shared parts")) {
                continue;
            }
            if (!c.member.equals(last)) {
                System.out.println();
                System.out.println("== " + c.member);
                last = c.member;
            }
            System.out.printf("%s %s / %s  [%s]%n      -> %s%n", c.handled ? "ok " : "BAD", c.feature, c.scenario, c.input, c.result);
        }
        int bad = ErrorDemo.crashed(cases).size();
        System.out.println();
        System.out.println(cases.size() + " cases, " + (cases.size() - bad) + " handled, " + bad + " crashed");
    }

    /** Lists the cases as numbers, then shows the one the user picks. */
    public void whatIf() {
        String member = menu.member();
        var all = ErrorDemo.run(menu.engine());
        ArrayList<ErrorDemo.Case> list = new ArrayList<>();
        for (ErrorDemo.Case c : all) {
            if (member.isEmpty() || c.member.toLowerCase().contains(member) || c.member.equals("shared parts")) {
                list.add(c);
            }
        }
        String last = "";
        for (int i = 0; i < list.size(); i++) {
            ErrorDemo.Case c = list.get(i);
            if (!c.member.equals(last)) {
                System.out.println();
                System.out.println("== " + c.member);
                last = c.member;
            }
            System.out.printf("%3d  %-18s %-34s [%s]%n", i + 1, c.feature, c.scenario, c.input);
        }
        while (true) {
            System.out.println();
            String pick = menu.ask("what if I ... (number, or enter to go back)");
            if (pick.isEmpty()) {
                return;
            }
            int n = InputValidator.choice(pick, list.size());
            if (n == -1) {
                System.out.println("type a number from 1 to " + list.size());
                continue;
            }
            ErrorDemo.Case c = list.get(n - 1);
            System.out.println("   what if   " + c.feature + ": " + c.scenario);
            System.out.println("   you type  " + c.input);
            System.out.println("   result    " + (c.handled ? (c.kind.startsWith("rejected") ? "REFUSED with a message, nothing crashed" : "ANSWERED safely, nothing crashed") : "CRASHED"));
            System.out.println("   the program says: " + c.result);
        }
    }

    public void experiments() {
        String member = menu.member();
        System.out.println("measuring on the real data, this takes a few seconds ...");
        String last = "";
        for (Experiments.Row r : Experiments.run(menu.engine())) {
            if (!member.isEmpty() && !r.member.toLowerCase().contains(member)) {
                continue;
            }
            if (!r.member.equals(last)) {
                System.out.println();
                System.out.println("== " + r.member);
                last = r.member;
            }
            System.out.println(r.feature + ": " + r.title);
            System.out.printf("      %-28s %12s%n      %-28s %12s   (%s)%n      %s%n",
                r.aLabel, trimNumber(r.aValue), r.bLabel, trimNumber(r.bValue), r.unit, r.takeaway);
        }
    }

    private static String trimNumber(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }
}
