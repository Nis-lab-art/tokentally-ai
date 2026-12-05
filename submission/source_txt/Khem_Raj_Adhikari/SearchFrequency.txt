package tokentally.searchfrequency;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Search frequency: counts how often each search is made, in a hash map saved to
 * {@code data/search_history.txt}, so the counts survive a restart. A tree map gives the top list,
 * which the search box shows as the "Popular" buttons.
 *
 * <p>The methods are synchronized because two people can search at the same time on the web page.
 *
 * @author Khem Raj Adhikari
 */
public class SearchFrequency {

    /** A search and how often it was made. */
    public record SearchCount(String query, int count) {
    }

    private final HashMap<String, Integer> counts = new HashMap<>();
    private final Path file;

    /** Loads the saved counts from the file, or starts empty when there is none. */
    public SearchFrequency(Path file) {
        this.file = file;
        load();
    }

    /**
     * Counts one more search and saves the counts. The hash map update is O(1) on average; saving
     * rewrites the file, O(number of different searches).
     *
     * @return how often this search has been made, this one included
     */
    public synchronized int record(String query) {
        if (query == null) {
            return 0;
        }
        String q = query.trim().toLowerCase();
        if (q.isEmpty()) {
            return 0;
        }
        int n = counts.merge(q, 1, Integer::sum);
        save();
        return n;
    }

    /** How often a search was made. O(1) on average. */
    public synchronized int count(String query) {
        if (query == null) {
            return 0;
        }
        return counts.getOrDefault(query.trim().toLowerCase(), 0);
    }

    /**
     * The most made searches, most first. A tree map from count to the searches with that count
     * (a tree set each, so they come a to z) is filled in O(n log n), then read from the highest
     * count down until {@code howMany} are taken.
     */
    public synchronized ArrayList<SearchCount> top(int howMany) {
        TreeMap<Integer, TreeSet<String>> byCount = new TreeMap<>((a, b) -> b - a);
        for (var e : counts.entrySet()) {
            byCount.computeIfAbsent(e.getValue(), k -> new TreeSet<>()).add(e.getKey());
        }
        ArrayList<SearchCount> out = new ArrayList<>();
        for (var e : byCount.entrySet()) {
            for (String query : e.getValue()) {
                if (out.size() == howMany) {
                    return out;
                }
                out.add(new SearchCount(query, e.getKey()));
            }
        }
        return out;
    }

    /** Number of different searches made. */
    public synchronized int size() {
        return counts.size();
    }

    // count TAB word
    private void load() {
        try {
            if (Files.exists(file)) {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    int tab = line.indexOf('\t');
                    if (tab > 0) {
                        try {
                            counts.put(line.substring(tab + 1), Integer.parseInt(line.substring(0, tab)));
                        } catch (NumberFormatException e) {
                            // skip bad line
                        }
                    }
                }
            }
        } catch (IOException e) {
            System.out.println("could not read search history, starting empty");
        }
    }

    private void save() {
        StringBuilder out = new StringBuilder();
        for (var e : counts.entrySet()) {
            out.append(e.getValue()).append('\t').append(e.getKey()).append('\n');
        }
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.writeString(file, out.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.out.println("could not save search history: " + e.getMessage());
        }
    }
}
