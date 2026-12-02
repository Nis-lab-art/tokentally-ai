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
3. Abhinav (45 s): Search `gemnii`, show the spell suggestion and the ranked pages, press **count** on the first page (Boyer-Moore and KMP).
4. Khem Raj (30 s): open the **Backend log** at the bottom, it shows the spell check distances, the index lookups, every ranking score and the cost formula of the top picks. Then the Insights tab: the data check per provider.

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

## 4.4 data quality per provider (Insights tab, menu option 11)

From the saved crawl: 81 pages, 195 prices. "no context" counts price rows, a model has one row per tier.

| provider | owner | pages | prices | models | no cached | no context | no max output | flagged |
|---|---|---|---|---|---|---|---|---|
| openai | Abhinav | 19 | 26 | 11 | 0 | 15 | 15 | 0 |
| gemini | Shrijana | 20 | 92 | 35 | 36 | 74 | 74 | 0 |
| anthropic | Nishan | 20 | 41 | 18 | 5 | 0 | 0 | 0 |
| zai | Aakriti | 5 | 22 | 22 | 2 | 19 | 19 | 0 |
| xai | Khem Raj | 17 | 14 | 7 | 0 | 0 | 14 | 0 |

"flagged" means a price failed a sanity check (cached above input, no price at all, over $1000, odd model id). All 195 pass. Missing values stay empty, we never guess. Each owner must explain their row (see section 6). The build check also compares parsed prices with values from the pages.

**How do you show what happened in the backend?** The **Backend log** at the bottom of the web page (closed by default) shows, for every request: the spell check suggestions with their edit distance, how many pages each keyword is on in the inverted index, the score of every ranked page split by keyword, the cost formula with real numbers for the top picks, the Boyer-Moore and KMP comparisons, and every page of a crawl.

# 5 data structures we used (basic questions)

Every member must know this table, and their own rows in detail. All of them are written by us or come from the JDK collections, no outside library.

| data structure | where (class) | owner | what it does for us | main operations and cost | why this one |
|---|---|---|---|---|---|
| queue (`ArrayDeque`) | WebCrawler | all five | urls still to visit, first in first out, so the crawl goes level by level (breadth first) | add at the end, take from the front, O(1) | BFS needs FIFO. A stack would go deep first and could follow one link chain to the page limit |
| hash set (`HashSet`) | WebCrawler, ZaiParser | all five, Aakriti | urls already seen, model ids already read | add and contains, O(1) on average | checking "seen before?" in a list would be O(n) for every link |
| hash map (`HashMap`) | InvertedIndex, SearchFrequency, Recommender, OpenAIParser, PriceHistory | Abhinav, Khem Raj, Nishan | key to value lookups: word → pages, search → count, model → cheapest tier, provider\|model\|tier → price | put and get, O(1) on average | the fastest lookup by key, order is not needed |
| inverted index (hash map of hash maps of lists) | InvertedIndex | Abhinav | word → page url → list of positions | add a page O(words), find a word O(1), phrase by position + 1 | a search reads one entry, not 81 pages. Positions give exact phrases |
| array list (`ArrayList`) | positions in the index, prices, pages, the heap's storage | everyone | ordered list that grows | get by index O(1), add at the end O(1) amortized | simple and fast for lists we read in order |
| tree map (`TreeMap`) | SearchFrequency, Trie | Khem Raj, Aakriti | keys kept sorted: count → searches for the top list, letter → child node in the trie | put, get O(log n), in order walk | gives the top searches and the trie's words in a to z order without sorting afterwards |
| trie | Trie, WordCompleter | Aakriti | words stored letter by letter, a count where a word ends | insert O(word length), find a prefix O(prefix length) | completion only walks the prefix, a list would check every word (about 30 times slower measured) |
| binary heap, our own (`util/Heap`) | SpellChecker, WordCompleter, PageRanker, Recommender | Nishan | always gives the best item next. Min heap or max heap by a comparator | push and pop O(log n), peek O(1) | we need only the top few (best 5 words, top 10 pages, cheapest 10 models). Written by us because the course asks for it, `PriorityQueue` is not used |
| 2D array (dynamic programming table) | EditDistance | Nishan | d[i][j] = fewest edits to turn the first i letters into the first j letters | fill the table O(a × b) time and space | the standard Levenshtein method, each cell from three neighbours |
| lps array (KMP prefix table) | KMPMatcher | Abhinav | for each position, the longest prefix that is also a suffix | build O(m), search O(n + m) | after a mismatch the text never moves back |
| bad character and good suffix tables | BoyerMoore | Abhinav | how far the word can jump after a mismatch | build O(m) for the bad character table, search usually far below n | skips most characters, 4.6 times fewer compared than KMP on our pages |
| linked hash map (`LinkedHashMap`) | PatternExtractor, spell suggestions, data problems | Aakriti, Nishan, Shrijana | a map that keeps the order things were added | like a hash map, O(1) | the page and the menu show results in a fixed, readable order |
| regular expressions (`java.util.regex`) | InputValidator, PatternExtractor, parsers | Shrijana, Aakriti, each parser owner | a pattern for tokens, money, dates, prices, context sizes | about linear in the text | the course features "data validation" and "finding patterns" are regex by definition |
| record (`Snapshot`) in an `AtomicReference` | Engine, SnapshotBuilder | Abhinav | all loaded data in one object that never changes | swap the whole thing at once after a crawl | a request never sees half old, half new data while a crawl runs |
| bounded queue (`ArrayDeque`) | Engine backend log | Abhinav, Nishan | the last 400 log lines for the page | add at the end, drop from the front, O(1) | old lines fall off, memory stays small |
| csv file per provider, one schema | DataStore | Abhinav | the saved data of every member in the same 14 columns | write each file, combine reads them all O(rows) | every member's data fits together, a wrong file is refused |

**Typical basic questions**

- *What is the difference between a hash map and a tree map?* Hash map: O(1) on average, no order. Tree map: O(log n), keys always sorted. We use the tree map only where we need the order (top searches, letters in the trie).
- *What is a heap, and how is it different from sorting?* A heap keeps the best item on top. Getting the top k is O(n + k log n) instead of sorting everything in O(n log n). With our small data both are about the same speed, we measured it and say so.
- *Why BFS and not DFS for the crawler?* BFS visits the pages closest to the pricing page first. With a page limit of 20 those are the most useful pages. DFS could spend the whole limit on one deep chain of links.
- *What is an inverted index?* A map from each word to where it appears, the opposite of a page that lists its words. A search looks up the word directly.
- *How does a trie save time?* Words with the same start share the same path, so finding all words for a prefix only walks that prefix.
- *Why a dp table for edit distance?* The distance of two words is built from the distances of their shorter prefixes, each cell needs only its left, top and top-left neighbour.
- *What is the lps table in KMP?* For each position in the word, the length of the longest part that is both a prefix and a suffix. After a mismatch we jump to that length instead of starting over.
- *Boyer-Moore in one sentence?* Compare from the right end of the word and, on a mismatch, jump as far as the bad character and good suffix tables allow.
- *Worst case of your search features?* Spell check O(vocabulary × a × b) but words of very different length are skipped. Ranking O(p log p) for p pages. Completion O(prefix + words under it).

# 6 each member

For your own files: say what the class is for, then go through it top to bottom, then the data structure and its cost, then the errors it handles. Your files are listed in `submission/FILES.md`.

## 6.1 Abhinav Pandey: OpenAI, inverted index, frequency count

Files: OpenAICrawler, OpenAIParser, InvertedIndex, Tokenizer, FrequencyCounter, BoyerMoore, KMPMatcher, WholeWord, and Engine, Snapshot, SnapshotBuilder, SearchService, Catalog, DataStore, and the web api with Nishan.

- **OpenAICrawler** starts at the OpenAI pricing page and follows only the model pages.
- **OpenAIParser**: every tier sits in its own tab, so the tab name is the tier. Tables without Model, Input and Output, or image, audio and fine tuning tables, are skipped. A row without prices, or whose model id fails a regex, is skipped. A second table for the same tier is a scheduled later price, so the first is kept and the change goes into notes. The cache write price goes into notes.
- **InvertedIndex**: hash map word → page → positions. Adding a page is O(words), a lookup O(1) on average, positions give phrase search.
- **BoyerMoore and KMP**: both count a word on a page and count the characters they compare. KMP: lps table, never goes back in the text, O(n + m). Boyer-Moore: bad character and good suffix rules, compares from the right and jumps. Worst case O(n·m), on real text it checks about 4.6 times fewer characters.
- **DataStore**: saves the pages, one csv per provider and the combined csv, `combine()` checks the schema.
- Data quality: 15 of 26 rows have no context window, the batch and flex tiers share a model page and some model pages are past the 20 page limit.

## 6.2 Nishan Giri: Anthropic, spell checking, cost calculator

Files: AnthropicCrawler, AnthropicParser, SpellChecker, EditDistance, Workload, WorkloadParser, CostCalculator, Recommender, Heap, ModelPrice, PriceHistory, and the web api with Abhinav.

- **AnthropicParser**: the tier comes from the heading above the table (Model pricing, Batch processing, Fast mode). The table has two header rows. A row without a model name is the long prompt row of the model above. Rows with the retired icon are skipped. Cache write prices go into notes.
- **EditDistance**: dp table, d[i][j] = fewest inserts, deletes and replaces, O(a × b).
- **SpellChecker**: words more than 2 letters longer or shorter are skipped before the table, words within distance 2 go into a min heap.
- **Cost**: days × (uncached input × input price + cached input × cached price + output × output price) / 1 million, long prices for long requests, the cheapest tier per model, a min heap gives the cheapest ten. `WorkloadParser` is the one place that turns form text into a workload.
- **Heap**: our own binary heap, O(log n) push and pop.
- Data quality: every context window found, 5 rows have no cached price because the batch or fast table does not list one.

## 6.3 Shrijana Karki: Gemini, page ranking, data validation

Files: GeminiCrawler, GeminiParser, PageRanker, InputValidator, PriceChecks, Page, ErrorDemo, BuildCheck.

- **GeminiParser**: the page is markdoc text, not html tables. `## Model name` starts a model, `{% tab title="Batch" %}` starts a tier, `---` separates rows, each cell starts with `* `. We keep the paid tier column. "$2.25 up to 200k, $4.50 above" becomes a short and a long price.
- **PageRanker**: score = keyword hits on the page from the index, a repeated keyword counts once, ties go to more distinct keywords, a max heap gives the top ten, O(n log n). It is not link based.
- **InputValidator**: regex for tokens, money, percent, dates (2026-02-30 fails), model ids, search text, menu choices. **PriceChecks**: sanity checks and the data quality table.
- Data quality: 74 of 92 rows have no context window because Gemini has 35 models and we stop at 20 pages, 36 rows have no cached price because some tiers do not list one.

## 6.4 Aakriti Mainali: Z.ai, word completion, finding patterns

Files: ZaiCrawler, ZaiParser, Trie, WordCompleter, PatternExtractor, Menu, Experiments.

- **ZaiParser**: plain tables with Model, Input, Cached Input, Cached Input Storage, Output. "Free" is 0, "-" is not listed. A model in two tables is kept once (hash set).
- **Trie and WordCompleter**: words go in letter by letter with a count where they end, completion walks the prefix O(length) and a heap returns the most used words.
- **PatternExtractor**: regex for prices, context sizes, dated prices, long context limits, model ids, free offers, and the context window on a model page in both word orders.
- **Menu**: the command line, one command class per option, `./run.sh cli aakriti`.
- Data quality: only 5 pages, the pricing page links to few model pages, so 19 of 22 rows have no context window.

## 6.5 Khem Raj Adhikari: xAI, search frequency, html cleaning

Files: XaiCrawler, XaiParser, SearchFrequency, HtmlCleaner, and the menu commands for them.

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
| error handling (each) | 3 | section 4.2 and 4.3, 54 cases, the Backend log |
| teamwork | 3 | one shared interface and csv schema, combine step, `submission/FILES.md` |
| data structure variety | 3 | queue, hash set, hash map, tree map, trie, own heap, dp table, KMP lps table, Boyer-Moore tables, regex |
| testing | 3 | `./run.sh check` builds everything and runs `BuildCheck` on every feature, 54 bad input cases, experiments |
| creativity | 3 | cost calculator, price history, backend log, measured experiments |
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
