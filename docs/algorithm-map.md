# Algorithm map

<!-- @author Nishan Giri -->

One page for the defence: for each feature in the proposal, the code that does the work, the data structure, the cost, where a user sees it and how a request gets there. Every class below has a Javadoc header that says the same thing, so you can open the file and read the comment first.

All paths are under `core/src/main/java/tokentally/`.

## 1. Which files to know

`core` has 53 files. Only the first group is algorithm code.

| Group | Packages | What to know |
|---|---|---|
| **A. Algorithms** (20 files) | `util` `spellcheck` `completion` `frequency` `index` `ranking` `searchfrequency` `validation` `patterns` `cost` | every line of your own, and the table in section 2 for the rest |
| **B. Crawler and parsers** (22 files) | `crawler` `parser` `provider/*` | your own crawler and parser, plus how the BFS and robots.txt work |
| **C. Glue** (5 files) | `app` (`Engine`, `Snapshot`, `SnapshotBuilder`), `search` (`SearchService`), `catalog` | how a request reaches a feature (section 3) and how features feed each other (section 4) |
| **D. Plumbing and demo** | `storage` `model` `demo` | only if asked: saving files, the price record, the 54 error cases, the timings |

## 2. Feature → code

| Feature (owner) | Algorithm / data structure | Main method | Cost | Where a user sees it |
|---|---|---|---|---|
| Web Crawler (all) | BFS: `ArrayDeque` queue + `HashSet` of seen urls; robots.txt rules in a `HashMap` per site | `crawler/WebCrawler.crawl`, `crawler/RobotsTxtChecker.allowed` | O(pages + links) | About the data: pages we read, "Read the pricing pages again" |
| HTML Parser (each member) | hand-written tag scanning + `java.util.regex` | `parser/HtmlCleaner.text` and `.tables`, `provider/<name>/<Name>Parser.parse` | O(n) per page | every price in the app |
| Spell Checking (Nishan) | Levenshtein DP table + heap (top k) | `spellcheck/EditDistance.between`, `spellcheck/SpellChecker.suggest` | O(a·b) per word pair, O(V·a·b) per typo | Search: "did you mean", and the search runs again with the best word |
| Word Completion (Aakriti) | trie with a count per word + heap (top k) | `completion/Trie.wordsWithPrefix`, `completion/WordCompleter.complete` | O(P + m log k) | suggestions while typing in Search and Compare |
| Frequency Count (Abhinav) | KMP (LPS table) and Boyer-Moore (bad character + good suffix), both count comparisons | `frequency/KMPMatcher.count`, `frequency/BoyerMoore.count`, `frequency/FrequencyCounter.countAll` | KMP O(n + m); BM O(n/m) best, O(n·m) worst | model card: "Read more", the pages that name the model most (whole words only, the same word rule as the index) |
| Search Frequency (Khem Raj) | `HashMap` of counts saved to a file, `TreeMap` count → searches for the top list | `searchfrequency/SearchFrequency.record`, `.top` | record O(1) + file write; top O(n log n) | Search: the "Popular" buttons |
| Page Ranking (Shrijana) | keyword count from the index + heap (top k), ties by distinct keywords | `ranking/PageRanker.rank` | O(h + n log k) | Search: "Official pricing pages", best first |
| Inverted Indexing (Abhinav) | `HashMap` word → page → list of positions; phrase search by positions | `index/InvertedIndex.add`, `.postings`, `.phrase`, `index/Tokenizer.words` | lookup O(1) average | behind Search (every word lookup and the page scores); the "exact phrase" badge on a pricing page |
| Data Validation (Shrijana) | `java.util.regex` | `validation/InputValidator` (what users type), `validation/PriceChecks` (what we crawled) | O(length of the text) | red field messages in the calculator, a refused search, About the data: data check |
| Finding Patterns (Aakriti) | `java.util.regex` | `patterns/PatternExtractor.summary`, `.firstSize` | O(n) per pattern | model card: "Price notes"; the context window of models whose price table has none |
| **Workload Cost Calculator** (Nishan) | monthly cost formula + `HashMap` (cheapest tier per model) + heap (top k) | `cost/WorkloadParser.parse`, `cost/CostCalculator.monthly`, `cost/Recommender.recommend` | O(n + m log k) | Cost calculator tab |
| Additional features (shared) | plain filtering | `catalog/Catalog` | O(n) | Models tab (free models, price warnings, model card), Compare tab |

Letters: n = items or characters, m = word length or models, k = how many we keep, P = prefix length, V = known words, h = index entries.

### The shared heap

`util/Heap` (Nishan) is one binary heap ordered by a comparator. Four features call `Heap.top(items, k, bestFirst)`:

- each feature only writes its own **comparator** (what "best" means: closest word, most frequent word, highest score, lowest cost);
- `Heap.top` keeps at most **k** items: the worst of the kept items sits on top and is popped when a better one comes, so n candidates cost **O(n log k)**, not O(n log n) like sorting them all.

| Feature | "Best first" comparator |
|---|---|
| Spell Checking | smaller edit distance, then more frequent, then a to z |
| Word Completion | more frequent, then a to z |
| Page Ranking | higher score, then more distinct keywords, then url a to z |
| Cost Calculator | lower monthly cost, then model name a to z |

## 3. How a request reaches a feature

Every user action goes through `app/Engine`. Each of its public methods is one action, and its comment names the feature.

| User does | Web call | Path through the code |
|---|---|---|
| fills in the calculator | `POST /api/recommend` | `CostController` → `WorkloadParser.parse` (uses `InputValidator`) → `Engine.recommend` → `Recommender.recommend` → `CostCalculator.monthly` for each price → `Heap.top` |
| searches | `GET /api/search` | `Engine.search` → `SearchService.search`: `InputValidator.searchWord` → `SearchFrequency.record` → `SpellChecker.suggest` → `PageRanker.rank` (reads `InvertedIndex`) → `InvertedIndex.phrase` (the "exact phrase" badge) |
| types in a search or compare box | `GET /api/complete` | `Engine.complete` → `WordCompleter.complete` → `Trie.wordsWithPrefix` → `Heap.top` |
| opens a model card | `GET /api/frequency`, `GET /api/patterns` | `Engine.frequency` → `FrequencyCounter.countAll` → `BoyerMoore.count` and `KMPMatcher.count`; `Engine.patterns` → `PatternExtractor.summary` |
| opens the search page | `GET /api/top-searches?known=true` | `SearchFrequency.top` (searches with a typo are left out) |
| opens About the data | `GET /api/quality`, `/api/problems` | `PriceChecks.quality`, `PriceChecks.problems` |
| starts a crawl | `POST /api/crawl` | `Engine.recrawl` → `CrawlAll.run` → per provider `WebCrawler.crawl` and its parser → `SnapshotBuilder.build` |

The menu (`./run.sh cli`) calls the same `Engine` methods.

## 4. How the features feed each other

These links are easy to miss. `app/SnapshotBuilder` makes them when the data is loaded:

1. **Parsers → everything.** The five parsers fill `ModelPrice` records; every other feature reads those.
2. **Finding Patterns → Cost Calculator.** When a price table has no context window, `PatternExtractor.firstSize` reads it from the model's own page. Without it the calculator's "smallest context window" filter would drop those models.
3. **Inverted Index → Spell Checker and Trie.** The vocabulary is every word in the index plus every model id, with how often it occurs. The spell checker and the trie are built from that same vocabulary, so completion and "did you mean" always agree.
4. **Inverted Index → Page Ranking.** The ranker never reads page text, only the index's position lists (score = number of positions).
5. **Spell Checking → Page Ranking.** When no page has the typed words, `SearchService` searches again with the best suggestion for each word.
6. **Data Validation → every input.** The calculator form, the search box and the frequency count all pass `InputValidator` first. Crawled prices pass `PriceChecks`.

## 5. Questions to be ready for

| Question | Short answer |
|---|---|
| Why a heap and not a sort? | We need the best k out of n. `Heap.top` keeps only k items, O(n log k); a sort orders all n, O(n log n). |
| How is the heap a min heap and a max heap at once? | It puts first whatever the comparator puts first. Reverse the comparator and it is the other kind. `Heap.top` uses the reversed one to keep the worst of the best k on top. |
| Why is the Boyer-Moore bad character table 65,536 long? | One slot per possible Java `char`, so a lookup is O(1). |
| How is the good suffix table built? | By trying every shift for every position, O(m³). Words are a few dozen letters, so it takes microseconds. The textbook way is O(m). |
| Does `glm-5.3` match inside `glm-5.3-flash`? | No. `WholeWord` uses the tokenizer's rule: "-", "." or "_" followed by a letter or digit continues a word. So the frequency count and the index agree on what one word is. |
| Why save the search counts after every search? | A crash never loses them; it costs a few microseconds (measured on the Experiments tab). |
| How does phrase search use positions? | For each position p of the first word on a page, the second word must be at p + 1, the third at p + 2, and so on. Search "batch api": the pages where it is found get an "exact phrase" badge. |
| Why build the matchers once? | The KMP and Boyer-Moore tables depend only on the word, so `countAll` builds them once (O(m)) and reads every page with them (O(n) per page for KMP). |
