---
title: "TokenTally AI: defense preparation"
subtitle: "Group 10, COMP 8547, read this before the defense"
---

# 1 the rules for the day

- Upload the report, the slides and the source code (.java and .txt) by **11:59 pm the day before the defense** (`submission/build.sh` makes all of it).
- The talk is **7 to 10 minutes including the live demo**. Points are lost above 10 or under 7 minutes. Aim for **9 minutes** so there is a minute of room.
- **Every member presents.** After the talk each member gets their own questions.
- One laptop for slides and demo, do not switch. Bring a USB-C to HDMI adapter for a MacBook.
- The demo runs on the **saved data** (the combined csv). We do **not** crawl live during the talk.

Before the talk, on the demo laptop:

```
./run.sh web        (windows: run.bat web)   then open http://localhost:8080
```

Open the slides, check the adapter, keep `docs/demo/TokenTally_AI_Demo_95s.mp4` only as a backup if the laptop fails.

# 2 the 10 minute plan, everyone speaks

One person keeps a phone timer. The "by" column is when that slide must be finished.

| slide | who | seconds | by |
|---|---|---|---|
| 1 title, 2 our task | Abhinav | 60 | 1:00 |
| 3 who did what | Aakriti | 45 | 1:45 |
| 4 additional features | Nishan | 45 | 2:30 |
| 5 the pipeline | Khem Raj | 45 | 3:15 |
| 6 crawler, index, frequency, ranking | Abhinav (index, frequency), Shrijana (crawler line, ranking) | 70 | 4:25 |
| 7 completion, patterns, search frequency, spell check, calculator, validation | Aakriti, Khem Raj, Nishan, Shrijana, each their own row | 80 | 5:45 |
| 8 measured results | Shrijana | 45 | 6:30 |
| 9 live demo | see below | 135 | 8:45 |
| 10 references, thank you | Aakriti | 15 | 9:00 |

**Live demo, 2 minutes 15, on the web page:**

1. Nishan (45 s): Cost calculator, 2M input, 500K output, tick hide free models, read the best pick.
2. Shrijana (15 s): type `2 million` in the input field, the field turns red and says why.
3. Abhinav (45 s): Search `gemnii`: the spell suggestion, the search runs again with "gemini", the models and the official pricing pages ranked best first. Search `batch api`: the "exact phrase" badge comes from phrase search by positions. Then Models, click `claude-opus-5-5`: "Read more" lists the pages that name it most (Boyer-Moore and KMP), "Price notes" come from the regex patterns.
4. Khem Raj (30 s): the "Popular" buttons under the search box (search frequency, typos left out). Then the About the data tab: the data check per provider.

If the timer shows more than 6:45 when the demo starts, skip step 4.

## 2.1 fixes the Google Slides still need

- Slide 9 still plans a **live crawl**. Remove it, the demo uses the saved data. Use the four steps above.
- Slide 3 lists HtmlCleaner under Khem Raj, the code now agrees (`@author Khem Raj Adhikari`).
- Numbers on slide 5 (81 pages, 195 prices, 4,718 words) match the saved data. Keep them.
- Speaker notes: change "./run.sh crawl" in slide 9 to the demo above.

# 3 the product, in plain words

**What it does.** It reads the official pricing pages of OpenAI, Google Gemini, Anthropic Claude, Z.ai and xAI, puts every model price in one format, and tells you what your workload will cost per month on every model.

**Who would use it outside the course.**

- A developer or a startup picking a model for a new product: "we will send about 2 million tokens a day, which model is cheapest and how much will it cost?"
- A team that already pays for one provider and wants to know if moving or using batch would save money.
- Someone tracking price changes: price history shows when a provider got cheaper or more expensive.
- A student or researcher who needs a model with a large context window under a budget.

**Why it is useful.** For the same workload one model can cost over 100 times more than another, every provider shows prices differently (tiers, cached input, long context, batch), and third-party comparison sites often disagree. We only read the providers' own pages.

# 4 group questions, everyone must know these

**How did you combine five people's work?**
We agreed on three things first: the `Crawler` interface (start url and which links to follow), the `PriceParser` interface (html in, list of `ModelPrice` out) and the csv schema. `Providers` is one list of crawler and parser pairs. `CrawlAll` runs each pair, each parser's prices are written to its own file `data/prices/<provider>.csv`, and `DataStore.combine()` joins the five files into `data/prices.csv`. A file with different columns is refused ("does not follow the csv schema"), so one member can not break the combined file.

**Did every csv use the same pattern?** Yes, the same 14 columns in the same order:

| column | meaning | when the page does not list it |
|---|---|---|
| provider, model, tier | who, which model, standard / batch / flex / priority / fast | always set |
| input, cached_input, output | dollars per 1 million tokens | empty (-1 in Java) |
| long_input, long_cached_input, long_output | price for long prompts | empty |
| long_threshold | prompt size where the long price starts | empty |
| context_window, max_output | tokens | empty, filled from the model pages when we load |
| notes | cache write price, free, deprecated, scheduled change | empty text |
| url | the page the price came from | always set |

0 means free, empty means not listed. We never guess a value.

**Is the core using Spring Boot?** No. `core` is plain Java with only the JDK. `cli` (the menu) uses only `core`. `api` is a separate Spring Boot module that serves the web page and calls the same `core` classes. Each member's code is in `core` and runs without Spring Boot: `./run.sh cli nishan` shows only Nishan's menu options (also abhinav, shrijana, aakriti, khem).

**Why do the five crawler classes look alike?** The crawling is shared (`WebCrawler`, breadth first). A provider crawler only says where to start and which links to follow, so they have the same shape on purpose. The parsers are very different, because every page is built differently.

**What is the spell checker's word list (corpus)?** It is built from our own crawled pages: every word in the 81 pages with how often it appears, plus every model id. About 4,700 words. No outside dictionary, so it knows `gemini` and `glm-4.5` but not general English words that are not on these pages. Suggestions are words within edit distance 2, the closest first, then the most common.

## 4.1 crawling and failure

| question | answer |
|---|---|
| How do you crawl? | breadth first from the pricing page: a queue of urls to visit and a hash set of urls seen, depth 2, at most 20 pages per provider |
| How do you avoid a page twice? | urls are normalized (no #part, no ?query, no trailing /) before the hash set |
| Are you polite to the sites? | robots.txt is read once per site and checked before every page, 400 ms between pages, the user agent names our course |
| How long does it wait for a page? | 15 seconds to connect, 30 seconds for the whole answer |
| What if a page does not answer? | a timeout, a lost connection, http 429 or 5xx is tried once more after 1.5 seconds. If it fails again it is logged and the crawl goes to the next url |
| Worst case for one page? | about 61.5 seconds (30 + 1.5 + 30) |
| A 404? | not retried, logged, the crawl goes on (our crawl has two 404 links on the Z.ai docs) |
| The whole site is down? | nothing is saved for that provider, the old saved data stays, the log says "failed, keeping the old saved data" |
| The page layout changed? | the parser finds no price, the old saved data stays, the log says "page changed and no price was found" |
| One parser crashes? | caught for that provider, the other four still parse |
| robots.txt can not be read? | treated as no rules, the page limit and the wait still apply |
| Can a crawl be stopped? | yes, the web page has **Stop the crawl**. It ends before the next page. A provider stopped half way keeps its old data, providers that finished keep their new data |
| How long is a crawl? | about one minute for 81 pages |
| No internet? | everything works on the saved data, only a new crawl needs internet |
| No saved data and no internet? | the program stops with one message that names the data folder |

## 4.2 how exceptions are handled (asked every time)

| where | what can go wrong | what we do |
|---|---|---|
| user input, menu and page | "2 million", `-`, `+`, symbols, 150 percent, empty | regex check (`InputValidator`, `WorkloadParser`) throws `IllegalArgumentException` with a short sentence. The menu prints "input problem: ...", the page marks the field |
| features | null or empty word, prefix or page | refused with a message or an empty result, never a crash (54 cases in `ErrorDemo`) |
| network | timeout, no connection, 404, 429, 5xx | `Fetcher` turns it into a short message, retries once when it makes sense |
| crawl | one page fails, user presses stop | logged, the crawl goes on, or ends before the next page |
| parse | a parser crashes or finds nothing | caught per provider, old data kept |
| files | a damaged csv row, a broken history line, a csv with other columns | the row or line is skipped and counted, a wrong schema is refused |
| two users at once | search counter, a crawl while people search | `synchronized` counter, the crawl builds a new snapshot and swaps it in only when it is complete |
| api | bad value, missing parameter, broken json, anything else | `ApiErrors`: 400 with a sentence and the field name, or a short 500. The stack trace only goes to the server log |
| menu | anything unexpected | caught in the menu loop, the menu keeps running |

## 4.3 strange input questions

All of these were run on the real code.

| you type in a token field | result |
|---|---|
| `-`, `+`, `--5`, `-500K`, `+2M` | refused: not a token amount, use 2M, 500K or 1,000,000 |
| empty or only spaces | refused: enter the input tokens per day |
| `1e6`, `NaN`, `Infinity`, `2,00,000`, `2.5.5M`, full width digits | refused |
| `999999999999B` | refused: not above 1000 trillion |
| `0` input and `0` output | refused: a workload of zero costs nothing |
| `2M`, ` 2m `, `2,000,000`, `2M tokens` | accepted as 2,000,000 |
| `150` as cached percent | refused: a number from 0 to 100 |
| `$12.345` as budget | refused: should look like 50 or $49.99 |
| `<script>` in search | refused: letters, digits, spaces, dots and dashes only |

The fields are text boxes, not number boxes with + and - arrows, so there is no counter that can go below zero. Every value is checked by a regular expression on the server, so typing into the page and calling the api directly give the same answer.

## 4.4 data quality per provider (About the data tab, menu option 11)

From the saved crawl: 81 pages, 195 prices. "no context" counts price rows, a model has one row per tier.

| provider | owner | pages | prices | models | no cached | no context | no max output | flagged |
|---|---|---|---|---|---|---|---|---|
| openai | Abhinav | 19 | 26 | 11 | 0 | 15 | 15 | 0 |
| gemini | Shrijana | 20 | 92 | 35 | 36 | 74 | 74 | 0 |
| anthropic | Nishan | 20 | 41 | 18 | 5 | 0 | 0 | 0 |
| zai | Aakriti | 5 | 22 | 22 | 2 | 19 | 19 | 0 |
| xai | Khem Raj | 17 | 14 | 7 | 0 | 0 | 14 | 0 |

"flagged" means a price failed a sanity check (cached above input, no price at all, over $1000, odd model id). All 195 pass. Missing values stay empty, we never guess. Each owner must explain their row (see section 6). The build check also compares parsed prices with values from the pages.

**How do you show what happened in the backend?** The web page only shows what a user needs, every algorithm sits inside a feature (README, "Where each feature is on the web page"). The numbers behind them are in the menu (`./run.sh cli`: spell check with edit distances, inverted index lookup, frequency count with the comparisons of Boyer-Moore and KMP) and on the Experiments tab.

# 5 data structures and storage (basic questions)

Every member must know this section, and their own structures in detail. All structures are written by us or are plain JDK collections, no outside library.

## 5.1 every data structure we used

**Queue (ArrayDeque)**

- Where: WebCrawler (owner: all five)
- What it does: holds the urls still to visit, first in first out, so the crawl goes level by level (breadth first)
- Operations and cost: add at the end and take from the front, O(1)
- Why this one: breadth first search needs first in first out. A stack would go deep first and could spend the 20 page limit on one chain of links

**Hash set (HashSet)**

- Where: WebCrawler, ZaiParser (owner: all five, Aakriti)
- What it does: remembers urls already seen and model ids already read
- Operations and cost: add and contains, O(1) on average
- Why this one: checking "seen before?" in a list would cost O(n) for every link

**Hash map (HashMap)**

- Where: InvertedIndex, SearchFrequency, Recommender, OpenAIParser, PriceHistory (owner: Abhinav, Khem Raj, Nishan)
- What it does: key to value lookups: word to pages, search to count, model to its cheapest tier, provider and model and tier to a price
- Operations and cost: put and get, O(1) on average
- Why this one: the fastest lookup by key when the order does not matter

**Inverted index (hash map → hash map → list)**

- Where: InvertedIndex (owner: Abhinav)
- What it does: word → page url → list of positions where the word is
- Operations and cost: add a page O(words), find a word O(1) on average, a phrase by checking position + 1
- Why this one: a search reads one entry instead of all 81 pages, the positions give exact phrase search

**Array list (ArrayList)**

- Where: positions in the index, prices, pages, the inside of our heap (owner: everyone)
- What it does: an ordered list that grows
- Operations and cost: get by index O(1), add at the end O(1) on average
- Why this one: simple and fast for lists we read in order

**Tree map (TreeMap)**

- Where: SearchFrequency (top list), Trie (children of a node) (owner: Khem Raj, Aakriti)
- What it does: keeps keys sorted: count → searches, letter → child node
- Operations and cost: put and get O(log n), walk in sorted order
- Why this one: the top searches and the completed words come out already in order, no sort afterwards

**Trie**

- Where: Trie, WordCompleter (owner: Aakriti)
- What it does: stores words letter by letter, with a count where a word ends
- Operations and cost: insert O(word length), find a prefix O(prefix length), then collect the words below it
- Why this one: completion only walks the prefix, a list checks every word, about 30 times slower when we measured

**Binary heap, our own (util/Heap)**

- Where: SpellChecker, WordCompleter, PageRanker, Recommender (owner: Nishan)
- What it does: always gives the best item next, a comparator makes it a min heap or a max heap. `Heap.top(items, k, bestFirst)` keeps only the best k: the worst of the kept items sits on top and is popped when a better one comes
- Operations and cost: push and pop O(log n), peek O(1), top k of n items O(n log k)
- Why this one: we only need the top few (5 suggestions, 10 pages, 10 models). We wrote it ourselves, java.util.PriorityQueue is not used

**2D array, dynamic programming table**

- Where: EditDistance (owner: Nishan)
- What it does: d[i][j] = fewest inserts, deletes and replaces to turn the first i letters of one word into the first j letters of the other
- Operations and cost: fill the table O(a × b) time and space
- Why this one: the standard Levenshtein method, each cell comes from its left, top and top-left neighbours

**lps array (KMP prefix table)**

- Where: KMPMatcher (owner: Abhinav)
- What it does: for each position of the word, the longest part that is both a prefix and a suffix
- Operations and cost: build O(m), search O(n + m)
- Why this one: after a mismatch the text never moves back

**Bad character and good suffix tables**

- Where: BoyerMoore (owner: Abhinav)
- What it does: how far the word may jump after a mismatch
- Operations and cost: build the tables once per word, the search usually checks far fewer than n characters
- Why this one: on our pages it compares about 4.6 times fewer characters than KMP

**Linked hash map (LinkedHashMap)**

- Where: PatternExtractor, spell suggestions, data problems (owner: Aakriti, Nishan, Shrijana)
- What it does: a map that keeps the order things were added
- Operations and cost: like a hash map, O(1)
- Why this one: results show in a fixed, readable order

**Regular expressions (java.util.regex)**

- Where: InputValidator, PatternExtractor, WorkloadParser, the parsers (owner: Shrijana, Aakriti, Nishan, each parser owner)
- What it does: patterns for tokens, money, dates, prices, context sizes, model ids
- Operations and cost: about linear in the text
- Why this one: the course features data validation and finding patterns are regular expressions by definition

**Snapshot record in an AtomicReference**

- Where: Engine, SnapshotBuilder (owner: Abhinav)
- What it does: all loaded data (prices, pages, index, trie, spell checker, ranker) in one object that never changes
- Operations and cost: swap the whole object at once after a crawl, O(1)
- Why this one: a request never sees half old, half new data while a crawl runs

## 5.2 where we store things

We use **plain files in the `data/` folder**, no database. Everything the program needs is loaded into memory when it starts.

| file | what is in it | written by | read by |
|---|---|---|---|
| `data/raw/<provider>.html` | the pricing page of each provider, scripts and styles removed | the crawl (`DataStore.saveRaw`) | the parsers |
| `data/pages/<provider>.txt` | the clean text of every crawled page, each page starts with `@@url` and `@@title` lines | the crawl (`DataStore.savePages`) | the inverted index, trie, spell checker, patterns, frequency count |
| `data/prices/<provider>.csv` | one provider's prices in the 14 column schema | the parse step (`DataStore.savePricesFor`) | the combine step |
| `data/prices.csv` | all prices, the five files joined | `DataStore.combine()` | everything at start up |
| `data/price_history.csv` | date, provider, model, tier, input, cached, output, one line only when a price is new or changed, never rewritten | a crawl (`PriceHistory.record`) | the Price history tab, menu option 13 |
| `data/search_history.txt` | count, a tab, the search text, one line per search word | every search (`SearchFrequency`) | top searches |

In memory: after start up all data sits in one `Snapshot` (prices, pages, the index, the trie, the spell checker, the ranker). Requests only read it. A crawl builds a new snapshot and swaps it in when it is complete.

**Questions about storage**

- *Why files and not a database?* The data is small (about 2 MB, 195 prices, 81 pages) and is read once at start up. Files need no server, work offline and anyone can open them. A database would be the next step for many users or many crawls.
- *Why csv for prices?* One row per price with fixed columns, easy to read and to check by hand or in Excel, and the same format for all five members.
- *Why keep the raw html?* So we can parse again (`CrawlAll --reparse`) after fixing a parser, without crawling the sites again.
- *How do you load the data?* `DataStore` reads `prices.csv` and the page files, `SnapshotBuilder` builds the index, trie, spell checker and ranker, and fills context windows from the model pages with regex.
- *What happens if a file is damaged?* A damaged csv row is skipped and counted, a broken history line is skipped, a provider csv with other columns is refused, a missing data folder stops the program with one message.
- *Can two people write at the same time?* Search counts are `synchronized`. Only a crawl writes the data files, and only one crawl runs at a time.
- *How big does it get?* Price history only grows when a price changes, the search history has one line per distinct search, the rest is replaced by a crawl.
- *Where is the data in memory?* In the `Snapshot`: lists of `ModelPrice` and `Page`, the `InvertedIndex` (hash maps), the `Trie` (tree maps), the spell checker's word counts (hash map).

## 5.3 typical basic questions

- *Hash map against tree map?* Hash map: O(1) on average, no order. Tree map: O(log n), keys always sorted. We use the tree map only where the order matters.
- *What is a heap, and why not just sort?* A heap keeps the best item on top. `Heap.top` never holds more than k items, so the best k of n cost O(n log k) instead of O(n log n) for a full sort. With our small data both take about the same time, we measured it and say so.
- *Why BFS and not DFS for the crawler?* BFS visits the pages closest to the pricing page first, and with a limit of 20 pages those are the most useful.
- *What is an inverted index?* A map from each word to where it appears, the opposite of a page listing its words. A search looks the word up directly.
- *How does a trie save time?* Words with the same start share one path, so a prefix is found by walking only that prefix.
- *Why a dp table for edit distance?* The distance of two words is built from the distances of their shorter prefixes.
- *What is the lps table?* For each position of the word, the length of the longest part that is both a prefix and a suffix, so after a mismatch we jump there instead of starting again.
- *Boyer-Moore in one sentence?* Compare from the right end of the word and on a mismatch jump as far as the two tables allow.
- *Worst cases?* Spell check O(vocabulary × a × b) but very different lengths are skipped. Ranking O(p log p) for p pages. Completion O(prefix + words under it). Boyer-Moore O(n × m) on text like aaaa, near n / m on normal text.
- *Which structure did you write yourselves?* The heap, the trie, the inverted index, the dp table, the KMP and Boyer-Moore tables, the crawler's breadth first search. The JDK gives only the basic collections.

# 6 each member

For your own files: say what the class is for, then go through it top to bottom, then the data structure and its cost, then the errors it handles. Your files are listed in `submission/FILES.md`.

## 6.1 Abhinav Pandey: OpenAI, inverted index, frequency count

Files: OpenAICrawler, OpenAIParser, InvertedIndex, Tokenizer, FrequencyCounter, BoyerMoore, KMPMatcher, WholeWord, and Engine, Snapshot, SnapshotBuilder, SearchService, DataStore, and the web api with Nishan.
Extra feature, the **Models tab**: Catalog, CatalogController, models.js, CatalogCommand.

- **OpenAICrawler** starts at the OpenAI pricing page and follows only the model pages.
- **OpenAIParser**: every tier sits in its own tab, so the tab name is the tier. Tables without Model, Input and Output, or image, audio and fine tuning tables, are skipped. A row without prices, or whose model id fails a regex, is skipped. A second table for the same tier is a scheduled later price, so the first is kept and the change goes into notes. The cache write price goes into notes.
- **InvertedIndex**: hash map word → page → positions. Adding a page is O(words), a lookup O(1) on average, positions give phrase search.
- **BoyerMoore and KMP**: both count a word on a page and count the characters they compare. KMP: lps table, never goes back in the text, O(n + m). Boyer-Moore: bad character and good suffix rules, compares from the right and jumps. Worst case O(n·m), on real text it checks about 4.6 times fewer characters.
- **Models tab (Catalog)**: lists prices by provider and tier, the model card shows every tier of one model, free models and price warnings (notes that say price change, limited-time or deprecated). The card also counts how often the model's name occurs on its pages with his frequency count (`/frequency`), so Boyer-Moore and KMP do real work there.
- **DataStore**: saves the pages, one csv per provider and the combined csv, `combine()` checks the schema.
- Data quality: 15 of 26 rows have no context window, the batch and flex tiers share a model page and some model pages are past the 20 page limit.

## 6.2 Nishan Giri: Anthropic, spell checking, cost calculator

Files: AnthropicCrawler, AnthropicParser, SpellChecker, EditDistance, Workload, WorkloadParser, CostCalculator, Recommender, Heap, ModelPrice, and the web api with Abhinav.
Extra feature, the **Cost calculator tab**: CostController, calculator.js, CostCommand, with the cost classes above.

- **AnthropicParser**: the tier comes from the heading above the table (Model pricing, Batch processing, Fast mode). The table has two header rows. A row without a model name is the long prompt row of the model above. Rows with the retired icon are skipped. Cache write prices go into notes.
- **EditDistance**: dp table, d[i][j] = fewest inserts, deletes and replaces, O(a × b).
- **SpellChecker**: words more than 2 letters longer or shorter are skipped before the table, words within distance 2 go to `Heap.top`, which keeps the best 5 (closest, then most common).
- **Cost**: days × (uncached input × input price + cached input × cached price + output × output price) / 1 million, long prices for long requests, the cheapest tier per model, `Heap.top` keeps the cheapest ten, O(n log k). `WorkloadParser` is the one place that turns form text into a workload.
- **Heap**: our own binary heap, O(log n) push and pop.
- Data quality: every context window found, 5 rows have no cached price because the batch or fast table does not list one.

## 6.3 Shrijana Karki: Gemini, page ranking, data validation

Files: GeminiCrawler, GeminiParser, PageRanker, InputValidator, PriceChecks, Page, ErrorDemo, BuildCheck.
Extra feature, the **About the data tab**: InsightsController, insights.js, with PriceChecks.

- **GeminiParser**: the page is markdoc text, not html tables. `## Model name` starts a model, `{% tab title="Batch" %}` starts a tier, `---` separates rows, each cell starts with `* `. We keep the paid tier column. "$2.25 up to 200k, $4.50 above" becomes a short and a long price.
- **PageRanker**: score = keyword hits on the page from the index, a repeated keyword counts once, ties go to more distinct keywords, `Heap.top` keeps the best ten, O(n log k). It is not link based.
- **InputValidator**: regex for tokens, money, percent, dates (2026-02-30 fails), model ids, search text, menu choices. **PriceChecks**: sanity checks and the data quality table.
- **About the data tab**: the data quality table per provider and the list of flagged prices both come from PriceChecks, so this tab shows her validation on the real crawl. It also lists the pages we read and has the button for a new crawl.
- Data quality: 74 of 92 rows have no context window because Gemini has 35 models and we stop at 20 pages, 36 rows have no cached price because some tiers do not list one.

## 6.4 Aakriti Mainali: Z.ai, word completion, finding patterns

Files: ZaiCrawler, ZaiParser, Trie, WordCompleter, PatternExtractor, Menu, Experiments.
Extra feature, the **Compare tab**: Comparison, CompareController, compare.js, CompareCommand.

- **ZaiParser**: plain tables with Model, Input, Cached Input, Cached Input Storage, Output. "Free" is 0, "-" is not listed. A model in two tables is kept once (hash set).
- **Trie and WordCompleter**: words go in letter by letter with a count where they end, completion walks the prefix O(length) and `Heap.top` keeps the most used words.
- **PatternExtractor**: regex for prices, context sizes, dated prices, long context limits, model ids, free offers, and the context window on a model page in both word orders.
- **Compare tab (Comparison)**: the standard prices of up to 10 models side by side, the cheapest one named. A name that is not found gets "Did you mean …?" from her trie (`/complete`), so word completion fixes typos here.
- **Menu**: the command line, one command class per option, `./run.sh cli aakriti`.
- Data quality: only 5 pages, the pricing page links to few model pages, so 19 of 22 rows have no context window.

## 6.5 Khem Raj Adhikari: xAI, search frequency, html cleaning, price history

Files: XaiCrawler, XaiParser, SearchFrequency, HtmlCleaner, and the menu commands for them.
Extra feature, the **Price history tab**: PriceHistory, HistoryController, history.js, HistoryCommand.

- **PriceHistory**: after every crawl, a hash map holds the last price of each provider, model and tier; a price that is new or different is appended to `data/price_history.csv` (the file is created when missing, never rewritten). The Price history tab shows the changes and the new models.
- **XaiParser**: a text table with a context column, a short and a long context price (200k and above), a separate table for the batch discount, and a small table for grok 4.7 fast.
- **HtmlCleaner**: removes script, style, svg, nav, header, footer and head, turns tags into text in one pass O(n). AI Studio keeps its text inside noscript, so if almost nothing is left it tries again keeping that. `tables()` reads every table with its heading and tab.
- **SearchFrequency**: hash map search → count, saved to a file after every search, a tree map for the top list, broken lines are skipped, `synchronized`.
- Also be ready for the shared crawler questions in 4.1.
- Data quality: no xAI page lists the max output, so 14 of 14 rows are empty there, every context window is found.

# 7 rubric check

| criterion | points | our evidence |
|---|---|---|
| feature development (each) | 3 | own crawler and parser plus two features each, `@author` on every file |
| question answering (each) | 3 | this document, practise section 6 out loud |
| presentation (each) | 3 | everyone speaks, section 2 |
| error handling (each) | 3 | section 4.2 and 4.3, 54 cases |
| teamwork | 3 | one shared interface and csv schema, combine step, `submission/FILES.md` |
| data structure variety | 3 | queue, hash set, hash map, tree map, trie, own heap, dp table, KMP lps table, Boyer-Moore tables, regex |
| testing | 3 | `./run.sh check` builds everything and runs `BuildCheck` on every feature, 54 bad input cases, experiments |
| creativity | 3 | cost calculator, price history, model card with page facts, measured experiments |
| timing | 1 | 9 minutes planned, one timer |
| week 11 bonus | 1 | only if we defend in week 11 |

Weak spots to be honest about: the Error handling and Experiments tabs are hidden in the tab bar (the menu options 18 to 20 still show them), testing is one build check and not unit tests, Khem Raj has fewer files than the others, and Gemini misses most context windows.

# 8 hard questions

| question | answer |
|---|---|
| Did you use AI? | answer honestly, the report says some code was written with an AI assistant, each of us reviewed and can explain our part |
| The proposal said jsoup, why not? | we wanted no libraries in the core, so we wrote the HTML cleaner and parsers ourselves |
| Why only 20 pages per provider? | to be polite to the sites and keep a crawl near one minute, the cost is missing context windows for Gemini |
| Change something now? | practise: spell distance 2 to 1, a new token format in the regex, the crawl delay, then `./run.sh check` |
| What next? | more pages for Gemini, link based ranking, price alerts from price history |
