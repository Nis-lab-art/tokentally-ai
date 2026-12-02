package tokentally.app;

import java.util.ArrayList;

import tokentally.completion.Trie;
import tokentally.completion.WordCompleter;
import tokentally.index.InvertedIndex;
import tokentally.model.ModelPrice;
import tokentally.model.Page;
import tokentally.ranking.PageRanker;
import tokentally.search.SearchService;
import tokentally.spellcheck.SpellChecker;

/**
 * Everything built from one load or crawl: prices, pages and the search structures.
 * {@link SnapshotBuilder} makes it and nothing changes it after that. A new crawl builds a new
 * snapshot and {@link Engine} swaps it in at once.
 *
 * @author Abhinav Pandey
 */
public record Snapshot(
    ArrayList<ModelPrice> prices,
    ArrayList<Page> pages,
    InvertedIndex index,
    Trie trie,
    WordCompleter completer,
    SpellChecker spell,
    PageRanker ranker,
    SearchService search) {
}
