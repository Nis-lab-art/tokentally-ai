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
 * Builds the search structures from the loaded prices and pages, once per load or crawl. This is
 * where the features are wired to each other:
 *
 * <ol>
 *   <li>finding patterns fills in missing context windows and max outputs from each model's own
 *       page, which the cost calculator's context filter needs;</li>
 *   <li>the inverted index is built from every page;</li>
 *   <li>the vocabulary is every index word plus every model id, with how often it occurs;</li>
 *   <li>the trie (word completion) and the spell checker are both built from that vocabulary;</li>
 *   <li>the page ranker reads the index, and the search service uses all of them.</li>
 * </ol>
 *
 * @author Abhinav Pandey
 */
public class SnapshotBuilder {

    private SnapshotBuilder() {
    }

    /** Builds a new snapshot. The prices get their missing sizes filled in on the way. */
    public static Snapshot build(ArrayList<ModelPrice> prices, ArrayList<Page> pages) {
        fillSizesFromModelPages(prices, pages);

        InvertedIndex index = new InvertedIndex();
        for (Page p : pages) {
            index.add(p);
        }

        // the vocabulary: words on the pages and model ids, with their counts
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

    // sizes from model pages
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

    // is this the model page
    static boolean pageIsAbout(String url, String model) {
        String u = url.endsWith("/overview") ? url.substring(0, url.length() - 9) : url;
        String last = u.substring(u.lastIndexOf('/') + 1).toLowerCase();
        return last.equals(model) || ("claude-" + last).equals(model);
    }
}
