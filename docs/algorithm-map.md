# Algorithm map

<!-- @author Nishan Giri -->

The one page to read before the defence. It covers which code does each feature, how a request gets there, and short answers, with line numbers, to the questions markers asked other teams. Open the file at the line and read its Javadoc first: it says the same thing.

All paths are under `core/src/main/java/tokentally/` unless they start with `api/`. Know your own files line by line. For everyone else's, know the row in section 1.

## 1. Feature → code

| Feature (owner) | Algorithm / data structure | Main method | Cost | Where a user sees it |
|---|---|---|---|---|
| Web Crawler (all) | BFS: `ArrayDeque` queue + `HashSet` of seen urls; robots.txt rules per site | `crawler/WebCrawler.crawl`, `crawler/RobotsTxtChecker.allowed` | O(pages + links) | About the data: "Read the pricing pages again" |
| HTML Parser (each member) | hand-written tag scanning + `java.util.regex` | `parser/HtmlCleaner.text` and `.tables`, `provider/<name>/<Name>Parser.parse` | O(n) per page | every price in the app |
| Spell Checking (Nishan) | Levenshtein DP table + heap (top k) | `spellcheck/EditDistance.between`, `spellcheck/SpellChecker.suggest` | O(a·b) per word pair, O(V·a·b) per typo | Search: "did you mean", and the search runs again with the best word |
| Word Completion (Aakriti) | trie with a count per word + heap (top k) | `completion/Trie.wordsWithPrefix`, `completion/WordCompleter.complete` | O(P + m log k) | suggestions while typing in Search and Compare |
| Frequency Count (Abhinav) | KMP (LPS table) and Boyer-Moore (bad character + good suffix); both count comparisons | `frequency/KMPMatcher.count`, `frequency/BoyerMoore.count`, `frequency/FrequencyCounter.countAll` | KMP O(n + m); BM O(n/m) best, O(n·m) worst | model card: "Read more" (the pages that name the model most) |
| Search Frequency (Khem Raj) | `HashMap` of counts saved to a file, `TreeMap` count → searches for the top list | `searchfrequency/SearchFrequency.record`, `.top` | record O(1) + file write; top O(n log n) | Search: the "Popular" buttons |
| Page Ranking (Shrijana) | keyword count from the index + heap (top k), ties by distinct keywords | `ranking/PageRanker.rank` | O(h + n log k) | Search: "Official pricing pages", best first |
| Inverted Indexing (Abhinav) | `HashMap` word → page → list of positions; phrase search by positions | `index/InvertedIndex.add`, `.postings`, `.phrase`, `index/Tokenizer.words` | lookup O(1) average | behind Search; the "exact phrase" badge |
| Data Validation (Shrijana) | `java.util.regex` | `validation/InputValidator` (what users type), `validation/PriceChecks` (what we crawled) | O(length of text) | red field messages, a refused search, About the data: data check |
| Finding Patterns (Aakriti) | `java.util.regex` | `patterns/PatternExtractor.summary`, `.firstSize` | O(n) per pattern | model card: "Price notes"; fills in missing context windows |
| **Workload Cost Calculator** (Nishan) | monthly cost formula + `HashMap` (cheapest tier per model) + heap (top k) | `cost/WorkloadParser.parse`, `cost/CostCalculator.monthly`, `cost/Recommender.recommend` | O(n + m log k) | Cost calculator tab |
| Additional features (shared) | plain filtering | `catalog/Catalog` | O(n) | Models tab (filters, free models, warnings, model card), Compare tab |

Letters: n = items or characters, m = word length or models, k = how many we keep, P = prefix length, V = known words, h = index entries.

### The shared heap

`util/Heap` (Nishan) is one binary heap ordered by a comparator. Four features call `Heap.top(items, k, bestFirst)`. Each feature writes only its own comparator. `Heap.top` keeps at most k items: the worst of the kept items sits on top and is popped when a better one comes. So n candidates cost O(n log k) instead of O(n log n) for sorting them all.

| Feature | "Best first" comparator | Where |
|---|---|---|
| Spell Checking | smaller edit distance, then more frequent, then a to z | `SpellChecker.java:35`, call at `:90` |
| Word Completion | more frequent, then a to z | `WordCompleter.java:18`, call at `:38` |
| Page Ranking | higher score, then more distinct keywords, then url a to z | `PageRanker.java:34`, call at `:79` |
| Cost Calculator | lower monthly cost, then model name a to z | `Recommender.java:26`, call at `:79` |

`Heap.java`: push (sift up) `:49`, pop (sift down) `:68`, `top` `:107`, the reversed comparator `:113`, the pop of the worst `:117`.

## 2. How a request reaches a feature

Every user action goes through `app/Engine`; each public method is one action. The menu (`./run.sh cli`) calls the same methods.

| User does | Web call | Path through the code |
|---|---|---|
| fills in the calculator | `POST /api/recommend` | `CostController` → `WorkloadParser.parse` (uses `InputValidator`) → `Engine.recommend` → `Recommender.recommend` → `CostCalculator.monthly` per price → `Heap.top` |
| searches | `GET /api/search` | `Engine.search` → `SearchService.search`: `InputValidator.searchWord` → `SearchFrequency.record` → `SpellChecker.suggest` → `PageRanker.rank` (reads `InvertedIndex`) → `InvertedIndex.phrase` |
| types in a search or compare box | `GET /api/complete` | `Engine.complete` → `WordCompleter.complete` → `Trie.wordsWithPrefix` → `Heap.top` |
| opens a model card | `GET /api/frequency`, `/api/patterns` | `FrequencyCounter.countAll` → `BoyerMoore.count` and `KMPMatcher.count`; `PatternExtractor.summary` |
| opens the search page | `GET /api/top-searches?known=true` | `SearchFrequency.top` (searches with a typo are left out) |
| starts a crawl | `POST /api/crawl` | `Engine.recrawl` → `CrawlAll.run` → per provider `WebCrawler.crawl` and its parser → `SnapshotBuilder.build` |

## 3. How the features feed each other

`app/SnapshotBuilder` makes these links when the data is loaded:

1. **Parsers → everything.** The five parsers fill `ModelPrice` records; every other feature reads those.
2. **Finding Patterns → Cost Calculator.** When a price table has no context window, `PatternExtractor.firstSize` reads it from the model's page, so the "smallest context window" filter does not drop that model.
3. **Inverted Index → Spell Checker and Trie.** Both are built from one vocabulary (index words + model ids, with counts), so completion and "did you mean" agree.
4. **Inverted Index → Page Ranking.** The ranker reads only the index's position lists (score = number of positions), never page text.
5. **Spell Checking → Page Ranking.** When no page has the typed words, `SearchService` searches again with the best suggestion.
6. **Data Validation → every input.** The calculator form, the search box and the frequency count all pass `InputValidator` first; crawled prices pass `PriceChecks`.

## 4. Questions asked at other defences

Answer in one or two sentences, then open the file at the line.

### Crawler

| Question | Answer | Show |
|---|---|---|
| How did you crawl? Show it in code. | BFS from the provider's pricing page. Take a url from the queue, check robots.txt, download, add the links the provider's crawler wants to follow (its pricing and model pages) to the queue. A `HashSet` stops us visiting a page twice. At most 20 pages, depth 2, 400 ms between requests, `TokenTallyBot` user agent. | `WebCrawler.java` queue `:71`, seen `:73`, loop `:81`, robots `:89`, add link `:114`, pause `:121`; limits `CrawlAll.java:49` |
| How does robots.txt work? | We fetch it once per site and keep its `Allow`/`Disallow` rules for every crawler (`*`) in a `HashMap` by site. Every url is checked before it is fetched: the longest rule that matches wins, and allow wins a tie. | `RobotsTxtChecker.java:28`, rules `:72` |
| Why didn't you stop the crawl part way? | You can. About the data has a Stop button; the crawler checks the flag before each page and keeps the old saved data for any provider not finished. | `Engine.java:78`, `WebCrawler.java:82`, `CrawlAll.java:45`, `:52` |
| What if a site is down or changes? | The fetch is tried twice (timeout, 429, 5xx). If nothing or no price comes back, we keep the old data; a failed crawl never wipes it. | `Fetcher.java:38`, `:75`; `CrawlAll.java:57`, `:70` |
| Did all providers end up in the same CSV / format? | Yes. Every parser fills the same `ModelPrice` record, and every file has the same 14-column header. Files with another header are refused; bad rows are counted and skipped. | `DataStore.java:20`, `combine` `:110`, `:124`, bad rows `:174` |

### Data structures and heap

| Question | Answer | Show |
|---|---|---|
| Why a hash map? | We look things up by key all the time (word → pages, query → count, url → seen). A hash map does it in O(1) on average; a list would be O(n) per lookup. | `InvertedIndex.java:18`, `SearchFrequency.java:50`, `WebCrawler.java:73` |
| Did you try other data structures? | Yes, and we can say why we did not use them: a sorted list for the top k (O(n log n) against the heap's O(n log k)); scanning every page per search (O(all text)) instead of the inverted index; a `HashMap` of words for completion (would check every word) instead of the trie (walks only the prefix). `TreeMap` is used where we need order: the top searches list. | section 1 |
| How do you apply the min heap? Show min/max in code. | One heap class; the comparator decides. `Heap.top` reverses the "best first" comparator, so the worst kept item is on top (a min heap for scores, a max heap for costs) and is popped when there are more than k. | `Heap.java:107`, `:113`, `:117` |
| How did you implement page ranking? Same file? | `PageRanker.rank`: for every search word, get its positions per page from the inverted index, add their count to the page's score, count distinct words found. Then `Heap.top` picks the best pages. Ranking is one file (`ranking/PageRanker.java`); the heap is shared (`util/Heap.java`); the index is in `index/`. | `PageRanker.java:63`, `:73`, `:75`, `:76`, `:79` |

### Search frequency

| Question | Answer | Show |
|---|---|---|
| When I search on the web, where is it recorded? Which file? | Every search goes through `SearchService.search`, which calls `record`. The count goes up in the `HashMap` and the whole map is saved at once to `data/search_history.txt`, one `count TAB query` line per search. | `SearchService.java:74` → `SearchFrequency.java:42`, `:50`, `:51`; path `Engine.java:45` |
| How does the program create the file (you didn't make it by hand)? Which line? | `save()` makes the folder if it is missing (`Files.createDirectories`, line 116), then `Files.writeString` creates the file or overwrites it (line 117). On start, `load()` reads it when it exists. | `SearchFrequency.java:110`, `:116`, `:117`, load `:91` |
| How is the top list made? | `TreeMap` from count to the searches with that count, read from the highest count down. | `SearchFrequency.java:68` |

### Regex, validation and errors

| Question | Answer | Show |
|---|---|---|
| What validation rules do you use? | `InputValidator` patterns: token amounts (`2M`, `500K`, `1,000,000`), money (`$50`, `49.99`, two decimals at most), percent 0–100, search words (letters, digits, space, `. _ -`, up to 61 characters), model ids, dates. Crawled prices: `PriceChecks` (odd model name, no price, cached > input, long context cheaper than short, over $1000). | `InputValidator.java:19`–`:28`; `PriceChecks.java:30`–`:45` |
| Do you allow negative values? | No. None of the number patterns has a minus sign, so `-5` does not match and the user gets a message saying what to type. | `InputValidator.java:19`, `:21`, `:26`; messages `WorkloadParser.java:75`, `:94`, `:112` |
| Hardest part of the regex? | One general pattern for sizes that every provider writes differently: "128K context window", "context window: 1M", "1,000,000 tokens". We have a size pattern plus two forms (label after, label before). Prices: `$` with or without commas and decimals. | `PatternExtractor.java:36`, `:37`, `:40`; `Prices.java:18` |
| How did you handle errors / exceptions? Which exceptions? | Bad input → `IllegalArgumentException` with a short sentence, which the web shows as a 400 `{error, field}` in red under the field. Missing data at start → `IllegalStateException` with the data path. Network errors → `Exception` from `Fetcher`, caught per page so the crawl goes on. File errors → `IOException` caught, message printed, app keeps running. Anything else → 500 "something went wrong", never a stack trace. | `ApiErrors.java:20`–`:45`; `Engine.java:52`; `WebCrawler.java:100`; `SearchFrequency.java:105`, `:118` |

## 5. Marker suggestions and our answer

| Suggestion | What we have / what to say |
|---|---|
| How do you rank one AI model as better than another? | We rank by price for your workload, not by quality: the calculator gives the cheapest models for your tokens per month (`Recommender`). Page ranking ranks pricing pages by how often your words occur; it does not judge models. |
| Filter by different fields? | Models tab: provider, tier, sort, all / free / price warnings. Calculator: provider, monthly budget, smallest context window, batch allowed, skip free models. |
| Search with letters and combinations | A typo is corrected (spell check), a prefix is completed (trie), several words are searched together and an exact phrase gets a badge (positions), and model ids match directly. |
| Allow any word, don't restrict search | Search allows letters, digits, spaces and `. _ -` up to 61 characters, which covers every model id and pricing word. Other symbols are refused to keep the input safe and the index simple. |
| Don't allow negative values | Already refused (section 4). |
| How does comparison work? | Up to 10 models, standard tier only so prices compare like for like; the cheapest by input + output is named. `Catalog.java:44`, `:49`, `:54`. |
| Don't make the features separate (e.g. regex on its own) | Done. Patterns show up as "Price notes" in the model card, validation as messages under the fields, frequency as "Read more", ranking as the order of pricing pages. There is no regex tab. |
| Users shouldn't have to know the features exist (page ranking, ...) | Done. The page has no scores, comparison counts or log; the demo tabs (Error handling, Experiments) are hidden. |

## 6. Algorithm questions to be ready for

| Question | Short answer |
|---|---|
| Why a heap and not a sort? | We need the best k of n. The heap keeps only k items, O(n log k); a sort orders all n, O(n log n). |
| Why is the Boyer-Moore bad character table 65,536 long? | One slot per possible Java `char`, so a lookup is O(1). |
| How is the good suffix table built? | By trying every shift for every position, O(m³). Words are a few dozen letters, so it takes microseconds. The textbook way is O(m). |
| Does `glm-5.3` match inside `glm-5.3-flash`? | No. `WholeWord` uses the tokenizer's rule: "-", "." or "_" followed by a letter or digit continues a word. The frequency count and the index agree on what one word is. |
| Why save the search counts after every search? | A crash never loses them, and it costs a few microseconds. |
| How does phrase search use positions? | For each position p of the first word on a page, the second word must be at p + 1, the third at p + 2, and so on (`InvertedIndex.java:63`). |
| Why build the matchers once? | The KMP and Boyer-Moore tables depend only on the word, so `countAll` builds them once and reads every page with them (`FrequencyCounter.java:36`). |
