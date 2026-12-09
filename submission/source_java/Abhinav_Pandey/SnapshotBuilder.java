package tokentally.app;

import java.util.ArrayList;
import java.util.HashMap;

import tokentally.completion.Trie;
import tokentally.completion.WordCompleter;
import tokentally.index.InvertedIndex;
import tokentally.model.ModelPrice;
import tokentally.model.Page;
import tokentally.patterns.PatternExtractor;
import tokentally.ranking.PageRanker;
import tokentally.search.SearchService;
import tokentally.spellcheck.SpellChecker;

/**
 * Builds the search structures once per load or crawl: index, trie, spell checker, ranker and search.
 *
 * @author Abhinav Pandey
 */
public class SnapshotBuilder {

    private SnapshotBuilder() {
    }

    /** Builds a new snapshot. */
    public static Snapshot build(ArrayList<ModelPrice> prices, ArrayList<Page> pages) {
        fillSizesFromModelPages(prices, pages);

        InvertedIndex index = new InvertedIndex();
        for (Page p : pages) {
            index.add(p);
        }

        // every word on the pages plus the model ids, with counts
        HashMap<String, Integer> vocab = new HashMap<>(index.totals());
        for (ModelPrice p : prices) {
            vocab.merge(p.model, 1, Integer::sum);
        }
        Trie trie = new Trie();
        for (var e : vocab.entrySet()) {
            trie.insert(e.getKey(), e.getValue());
        }
        WordCompleter completer = new WordCompleter(trie);
        SpellChecker spell = new SpellChecker(vocab, 2);
        PageRanker ranker = new PageRanker(index);
        SearchService search = new SearchService(prices, index, spell, ranker);
        return new Snapshot(prices, pages, index, trie, completer, spell, ranker, search);
    }

    // fill in missing sizes from the model pages
    private static void fillSizesFromModelPages(ArrayList<ModelPrice> prices, ArrayList<Page> pages) {
        for (ModelPrice p : prices) {
            for (Page page : pages) {
                if (!page.provider.equals(p.provider) || !pageIsAbout(page.url, p.model)) {
                    continue;
                }
                // try both word orders
                if (p.contextWindow < 0) {
                    p.contextWindow = PatternExtractor.firstSize(PatternExtractor.CONTEXT_WINDOW_FIRST, page.text);
                }
                if (p.contextWindow < 0) {
                    p.contextWindow = PatternExtractor.firstSize(PatternExtractor.CONTEXT_WINDOW, page.text);
                }
                if (p.maxOutput < 0) {
                    p.maxOutput = PatternExtractor.firstSize(PatternExtractor.MAX_OUTPUT_FIRST, page.text);
                }
                if (p.maxOutput < 0) {
                    p.maxOutput = PatternExtractor.firstSize(PatternExtractor.MAX_OUTPUT, page.text);
                }
            }
        }
    }

    // is this page about this model?
    static boolean pageIsAbout(String url, String model) {
        String u = url.endsWith("/overview") ? url.substring(0, url.length() - 9) : url;
        String last = u.substring(u.lastIndexOf('/') + 1).toLowerCase();
        return last.equals(model) || ("claude-" + last).equals(model);
    }
}
