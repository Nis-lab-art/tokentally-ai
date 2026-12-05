package tokentally.crawler;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * Reads robots.txt and tells whether a path may be crawled. Each site's rules are fetched once and
 * kept in a hash map.
 *
 * @author Aakriti Mainali
 * @author Abhinav Pandey
 * @author Khem Raj Adhikari
 * @author Nishan Giri
 * @author Shrijana Karki
 */
public class RobotsTxtChecker {

    private final Fetcher fetcher;
    private final HashMap<String, ArrayList<String[]>> rulesBySite = new HashMap<>();

    /** A checker that downloads robots.txt with this fetcher. */
    public RobotsTxtChecker(Fetcher fetcher) {
        this.fetcher = fetcher;
    }

    /** Whether robots.txt lets us crawl this url. */
    public boolean allowed(String url) {
        URI u = URI.create(url);
        String site = u.getScheme() + "://" + u.getHost();
        ArrayList<String[]> rules = rulesBySite.get(site);
        if (rules == null) {
            rules = parse(fetcher.getQuietly(site + "/robots.txt"));
            rulesBySite.put(site, rules);
        }
        String path = u.getPath().isEmpty() ? "/" : u.getPath();
        return allowedByRules(rules, path);
    }

    /** The allow and disallow rules that apply to every crawler (user agent *). */
    public static ArrayList<String[]> parse(String robots) {
        ArrayList<String[]> rules = new ArrayList<>();
        if (robots == null) {
            return rules;
        }
        boolean forUs = false;
        boolean lastWasAgent = false;
        for (String raw : robots.split("\n")) {
            String line = raw.split("#")[0].trim();
            int colon = line.indexOf(':');
            if (colon < 0) {
                continue;
            }
            String key = line.substring(0, colon).trim().toLowerCase();
            String value = line.substring(colon + 1).trim();
            if (key.equals("user-agent")) {
                // grouped agents
                boolean star = value.equals("*");
                forUs = lastWasAgent ? (forUs || star) : star;
                lastWasAgent = true;
            } else {
                lastWasAgent = false;
                if (forUs && (key.equals("allow") || key.equals("disallow")) && !value.isEmpty()) {
                    rules.add(new String[] {key, value});
                }
            }
        }
        return rules;
    }

    /** The longest rule that matches the path decides; on a tie, allow wins. No rule means allowed. */
    public static boolean allowedByRules(ArrayList<String[]> rules, String path) {
        int bestLength = -1;
        boolean result = true;
        for (String[] rule : rules) {
            String prefix = rule[1].replace("*", "");
            if (rule[1].equals("*") || path.startsWith(prefix)) {
                int length = rule[1].equals("*") ? 0 : prefix.length();
                boolean allow = rule[0].equals("allow");
                if (length > bestLength || (length == bestLength && allow)) {
                    bestLength = length;
                    result = allow;
                }
            }
        }
        return result;
    }
}
