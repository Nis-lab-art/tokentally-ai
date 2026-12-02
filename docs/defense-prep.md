# defense preparation (group 10)

Read all of it. Every member must be able to answer the group questions and every question in their own section without looking at the code. Practise the "explain your file from top to bottom" part out loud.

## 0 the rules from the email

- deadline for the upload is 11:59 pm the day **before** the defense: report, presentation, source code as .java and .txt (`submission/`)
- 7 to 10 minutes including the live demo, every member must present, then questions to each person
- one laptop for slides and demo, do not switch. bring a usb-c to hdmi adapter for a MacBook
- about 50 minutes in total for the group, only one chance

Before the day: run the app on the demo laptop, open the slides, test the adapter, and keep `docs/demo/TokenTally_AI_Demo_95s.mp4` as a backup only (the demo has to be live).

## 1 who presents what (about 9 minutes)

| time | slide | who | says |
|---|---|---|---|
| 0:00 | 1 title, 2 task | Abhinav | group, the problem, the task copied from the proposal |
| 0:50 | 3 how it is built | Khem Raj | crawler, cleaner, parsers, csv, engine, menu and web |
| 1:35 | 4 who did what | Shrijana | the table, owner line in every file |
| 2:05 | 5 Abhinav | Abhinav | index, frequency count |
| 2:50 | 6 Nishan | Nishan | spell checking, cost calculator |
| 3:35 | 7 Shrijana | Shrijana | ranking, validation |
| 4:20 | 8 Aakriti | Aakriti | completion, patterns |
| 5:05 | 9 Khem Raj | Khem Raj | html cleaning, search frequency |
| 5:50 | 10 additional features | Nishan | see the table below |
| 6:20 | 11 errors and experiments | Shrijana, Aakriti | 54 cases, measured results |
| 6:50 | 12 live demo | Abhinav drives, each member says one line on their own step | see section 1.2 |
| 8:35 | 13 limits, 14 references | Aakriti | limits, next steps, thank you |

### 1.1 additional features, who owns and presents them

| feature | owner | files |
|---|---|---|
| workload cost calculator and recommendation | Nishan | Workload, CostCalculator, Recommender |
| price history | Nishan | PriceHistory |
| web api and web page (not a course requirement) | Abhinav and Nishan | ApiApplication, TokenTallyController, index.html |
| error handling demo, the 54 cases | Shrijana | ErrorDemo |
| measured experiments | Aakriti | Experiments |
| per provider csv and combine, data quality table | Abhinav | DataStore, Engine.quality |
| compare, model card, free models, price warnings | Khem Raj presents (shared) | Engine.compare, card, freeModels, warnings |

### 1.2 live demo, 1 minute 45 (start the app before the talk)

```
cd api && ./run.sh          (windows: run.bat)   then open http://localhost:8080
```

1. Nishan: Cost calculator, 2M in, 500K out, hide free, Find the cheapest
2. Shrijana: What if I… type "2 million" (field turns red with the reason)
3. Nishan: Search `gemnii` (did you mean gemini, ranked pages)
4. Abhinav: press count on the first page (Boyer-Moore and KMP numbers)
5. Aakriti: type `claude-op` (completion)
6. Khem Raj: Insights tab (top searches, data check per provider, patterns)
7. Abhinav: in a terminal `cd core && ./run.sh data abhinav`, option 15 `batch` (same core without Spring Boot)

Do **not** press "Crawl the live pages again" in the talk, it takes about a minute.

## 2 group questions (everyone must know these)

**What does the project do?**
It crawls the official pricing pages of five AI providers, turns every price into one format and lets the user search, compare and work out the monthly cost of a workload.

**How did you combine five people's work?**
We agreed on three things first:
1. the `Crawler` interface: every crawler gives `provider()`, `startUrl()` and `follow(url)`
2. the `PriceParser` interface: every parser takes the html and returns a list of `ModelPrice`
3. the csv schema below

Each member wrote their crawler, parser and two features against those. `CrawlAll` runs the five crawlers one after the other, each parser writes its own csv `core/data/prices/<provider>.csv`, then `DataStore.combine()` joins the five files into `core/data/prices.csv`. A file with different columns is refused ("does not follow the csv schema"), so one member can not break the combined file.

**Did you use the same pattern for every csv?**
Yes, the same 14 columns in the same order for all five:

| column | meaning | if the page does not list it |
|---|---|---|
| provider | openai, gemini, anthropic, zai, xai | always set |
| model | model id, for example gpt-6.2-astra | always set |
| tier | standard, batch, flex, priority, fast | always set |
| input, cached_input, output | dollars per 1 million tokens | empty (-1 in java) |
| long_input, long_cached_input, long_output | price for long prompts | empty |
| long_threshold | prompt size where the long price starts | empty |
| context_window, max_output | tokens | empty, filled later from the model pages |
| notes | cache write price, free, deprecated, scheduled change | empty text |
| url | page the price came from | always set |

0 means free, empty means not listed. We never guess a missing value.

**Is the core using Spring Boot?**
No. `core` uses only the JDK, it compiles with `javac` and has its own menu (`TokenTallyApp`). Nothing in `core` imports Spring (`grep springframework core` finds nothing). `api` is a separate Spring Boot project that calls the same `Engine`. It was added by Abhinav and Nishan, it is not a required feature, so it is not counted as a feature.

**Why does every crawler class look the same?**
The crawling itself is shared (`WebCrawler`, breadth first). A provider crawler only says where to start and which links to follow, so the five classes have the same shape on purpose. The differences are in the start url, the follow rule and above all in the parsers, because every page is built differently (see each member).

**How is the code split for the presentation?**
`submission/presentation_code/java` and `/txt` have every file side by side, not split by member or package. `submission/source_java` and `/source_txt` have the same files split by member. `submission/FILES.md` lists who owns what.

### 2.1 crawling and failure (asked a lot)

| question | answer |
|---|---|
| How do you crawl? | breadth first from the pricing page, a queue of urls to visit and a hash set of urls seen, depth 2, at most 20 pages per provider |
| How do you avoid the same page twice? | urls are normalized (no #part, no ?query, no trailing /) before they go into the hash set |
| Do you respect the site? | robots.txt is read once per site and checked before every page, 400 ms wait between pages, a user agent that names the course |
| How long does it wait for a page? | 15 seconds to connect, 30 seconds for the whole answer |
| What if a page does not answer? | a timeout, a dropped connection, http 429 or 5xx is tried once more after 1.5 seconds. If it fails again the error goes into the log and the crawl moves to the next url |
| Worst case for one page? | about 61.5 seconds (30 + 1.5 + 30) |
| What if it is a 404? | not retried, logged ("http 404 for ..."), the crawl goes on. Our real crawl has two 404 links on the Z.ai docs |
| What if the whole site is down? | the first page fails, so nothing is saved for that provider and the old saved data stays. The log says "failed, keeping the old saved data" |
| What if the site changed its layout? | the parser finds no price, so the old saved data is kept and the log says "page changed and no price was found" |
| What if one parser crashes? | it is caught per provider, the other four still parse |
| What if robots.txt can not be read? | we treat it as no rules (allowed). We still keep the page limit and the wait |
| What if robots.txt blocks a page? | it is skipped and logged ("robots.txt blocks ...") |
| How long is a full crawl? | about one minute for 81 pages |
| What if there is no internet at all? | the app uses the saved crawl in `core/data`, every feature works. Only "crawl again" needs internet |
| What if there is no saved data and no internet? | the program stops with one clear message: check the connection and the data folder |

### 2.2 how exceptions are handled (the main question)

| layer | what can go wrong | what we do |
|---|---|---|
| user input (menu and page) | "2 million", symbols, 150 percent, empty text | regex check in `InputValidator`, an `IllegalArgumentException` with a plain sentence. The menu prints "input problem: ...", the page marks the field |
| features | null or empty word, prefix or page | refused with a message or an empty result, never a crash (54 cases in `ErrorDemo`) |
| network | timeout, no connection, 404, 429, 5xx | `Fetcher` turns it into a short message, retries once when it makes sense |
| crawl | one page fails | logged, the crawl goes on |
| parse | parser crashes or finds nothing | caught per provider, old data kept |
| files | damaged csv row, broken history line, missing folder | the row or line is skipped and counted, the rest loads |
| two users at once | search counter | `synchronized`, tested with 20 threads |
| api | bad value, missing parameter, broken json, anything else | 400 with a sentence and the field name, or 500 "something went wrong", the stack trace only goes to the server log |
| menu | anything unexpected | caught in the menu loop, "something went wrong: ...", the menu keeps running |

Where we catch `Exception` broadly: the menu loop, the api handler, `Fetcher.getQuietly` (only used for robots.txt, null means no rules) and the per page and per provider crawl loops. Everywhere else we catch the specific type.

### 2.3 data quality per provider (menu option 11, Insights tab)

From the saved crawl (81 pages, 196 prices). "no context" counts price rows, a model has one row per tier.

| provider | pages | prices | models | no cached price | no context window | no max output | flagged |
|---|---|---|---|---|---|---|---|
| openai | 19 | 26 | 11 | 0 | 15 | 15 | 0 |
| gemini | 20 | 92 | 35 | 36 | 74 | 74 | 0 |
| anthropic | 20 | 41 | 18 | 5 | 0 | 0 | 0 |
| zai | 5 | 22 | 22 | 2 | 19 | 19 | 0 |
| xai | 17 | 15 | 8 | 0 | 1 | 15 | 0 |

"flagged" means a price failed a sanity check (cached above input, no input and no output, over $1000, odd model name). All 196 pass. Missing values are left empty, never guessed. The reasons are in each member's section.

**How do you know the prices are right?**
The test runner has prices copied by hand from the official pages on the crawl day and compares them with the parsed values. All checks pass.

## 3 each member

For each file: say what the class is for, then go through the methods in order, then the data structure and its cost, then the errors it handles.

### 3.1 Abhinav Pandey: OpenAI, inverted index, frequency count (+ shared Engine, DataStore, Tokenizer, WholeWord, + api with Nishan)

**OpenAICrawler**: starts at `developers.openai.com/api/docs/pricing`, follows only `/api/docs/models` and the pages under it.

**OpenAIParser**, top to bottom: `HtmlCleaner.tables(html)` gives every table with the tab it sits in (`data-content-switcher-pane data-value` = the tier). Skip tables that are not text tokens (no Model, Input, Output columns, or image, audio and fine tuning tables). For each row: skip it when it has no input and no output price, take the model id from the first word and skip it when it is not a real id (regex), then input, cached input, output with `Prices.first`. A hash map on provider|model|tier finds repeats. A second table for the same tier is a scheduled later price, so keep the first and write "scheduled price change, later input $x" into notes. The cache write price goes into notes. Returns the list.

**InvertedIndex**: `HashMap<String, HashMap<String, ArrayList<Integer>>>`, word → url → positions. `add(page)` tokenizes the page and adds every word's position, O(words). `postings(word)` is one hash lookup, O(1) on average. `phrase()` checks that the next word is at position + 1, so exact phrases work. Null page or null text is skipped.

**FrequencyCounter, BoyerMoore, KMPMatcher**: count one word on one page with both algorithms and return both counts and the characters each compared. KMP builds the lps table O(m) and never goes back in the text, O(n + m). Boyer-Moore compares from the right end and jumps with the bad character table and the good suffix table, usually checking far fewer characters (4.6 times fewer on our data). Only whole words count (`WholeWord`). An empty or null word throws "the word to search is empty", an unknown url throws "no crawled page with that url".

**DataStore**: saves the raw pricing page, the clean text of every page, one csv per provider and the combined csv. `combine()` checks every header against the schema. Damaged rows are counted in `badRows` and skipped.

**Engine**: loads the data, builds the index, the trie, the spell checker and the ranker, and has one method per feature so the menu and the api call the same code. `quality()` gives the data quality table.

Likely questions:
- Why keep positions and not only counts? For phrase search.
- Why both Boyer-Moore and KMP? To compare them, and KMP checks the Boyer-Moore count.
- What is the worst case of Boyer-Moore? O(n·m), for example a word like aaaa in a text of only a. On normal text it skips most characters, which is why it checks 4.6 times fewer than KMP here.
- OpenAI data quality: 15 of 26 rows have no context window because only the model pages we crawled list it, and some tiers (batch, flex) share the model page.
- What if OpenAI changes its tabs? The parser finds no table, so the old data is kept.

### 3.2 Nishan Giri: Anthropic, spell checking, cost calculator (+ shared ModelPrice, Prices, PriceHistory, Heap, + api with Abhinav)

**AnthropicCrawler**: starts at `platform.claude.com/docs/en/about-claude/pricing`, follows the models overview and every `/docs/en/models/<x>/overview` page.

**AnthropicParser**, top to bottom: the tier comes from the heading above the table (Model pricing = standard, Batch processing = batch, Fast mode = fast), other tables are skipped. The table has two header rows, so the real columns come from the second. Rows without a model name belong to the model above (Haiku 5.5 has a second row for prompts over 100k tokens, that becomes the long price). Fast mode can list two models in one cell, both get the price. Cache write 5 minute and 1 hour prices go into notes. Batch cached price follows the docs that the cache discount stacks with the 50 percent batch discount. Rows with the retired icon are skipped.

**EditDistance**: dp table `d[i][j]` = fewest inserts, deletes and replaces to turn the first i letters into the first j letters, O(a × b).

**SpellChecker**: for an unknown word, compare it with every known word within 2 letters of its length, keep words within distance 2 in a heap (smaller distance first, then the more common word). Null or empty word gives no suggestions.

**Workload, CostCalculator, Recommender**: cost = days × (uncached input × input price + cached input × cached price + output × output price) / 1 million. Long prices when one request is as big as the long limit. Recommender filters tier, provider, context, budget and free models, keeps the cheapest tier per model and returns the cheapest ten from a min heap.

**PriceHistory**: append only log, a line is written only when a price is new or different. Changes come from walking the log with a hash map of the last price per model.

**Heap**: our own binary heap in an array list, push moves up, pop moves down, O(log n). A comparator makes it a min or max heap.

Likely questions:
- Why skip words with a very different length? The distance is at least the length difference, so the dp table can be skipped.
- What does the calculator do with "2 million"? Refused, the field says to use 2M, 500K or 1,000,000.
- What with 0 tokens, 150 percent cached, a $0.01 budget? Refused, refused, "no model fits".
- What if a model has no cached price? Cached tokens are charged at the input price.
- Anthropic data quality: every context window is found, 5 rows have no cached price because the batch or fast table does not list one.

### 3.3 Shrijana Karki: Gemini, page ranking, data validation (+ shared Page, PriceParser, ErrorDemo, TestRunner)

**GeminiCrawler**: starts at `ai.google.dev/gemini-api/docs/pricing` (it redirects to AI Studio), follows the model pages on both sites.

**GeminiParser**, top to bottom: the page is markdoc text, not html tables. `## Gemini 3.8 Flash` starts a model (the real id is read from the `{% id %}` or the link), `{% tab title="Batch" %}` starts a tier, `---` separates rows, each cell starts with `* `. A row is feature, free tier, paid tier, we keep the paid price. "$2.25 prompts <= 200k, $4.50 prompts > 200k" becomes a short and a long price.

**PageRanker**: score = how many times the keywords are on the page (from the inverted index), a repeated keyword counts once, a tie goes to the page with more different keywords, then the url. All pages go into the max heap, the top ten come out, O(n log n).

**InputValidator**: regular expressions for tokens (2M, 1.5m, 500K, 1,000,000, at most 1000 trillion), money ($49.99), percent (0 to 100), dates (a real date, 2026-02-30 fails), model ids, search text (letters, digits, spaces, dots and dashes, at most 60) and menu choices. `problems(price)` flags prices that look wrong.

**ErrorDemo**: runs 54 bad inputs through every feature and reports how each was handled.

Likely questions:
- Why a max heap and not sort? Only the top ten are needed. At 81 pages it is as fast as a sort, we measured it and say so.
- Is this PageRank? No, it ranks by keyword count, as the course asks.
- How do you stop script tags in the search? The search regex only allows letters, digits, spaces, dots and dashes.
- Gemini data quality: 74 of 92 rows have no context window because Gemini has 35 models and we crawl at most 20 pages. 36 rows have no cached price because the free or batch tier does not list one.

### 3.4 Aakriti Mainali: Z.ai, word completion, finding patterns (+ shared Crawler, CrawlAll, TokenTallyApp, Experiments)

**ZaiCrawler**: starts at `docs.z.ai/guides/overview/pricing`, follows `/guides/llm/` and `/guides/vlm/`.

**ZaiParser**, top to bottom: plain tables with Model, Input, Cached Input, Cached Input Storage, Output. The heading says text or vision. "Free" is price 0, "-" means not listed. A model in two tables is kept once (hash set).

**Trie and WordCompleter**: every word goes in letter by letter with a count where it ends. Completion walks down the prefix, O(prefix length), then collects the words under it into a heap and returns the most used ones. Empty or null prefix gives nothing.

**PatternExtractor**: regular expressions for prices, context sizes, dated prices, long context limits, model ids and free offers, and the patterns that read the context window from a model page in both orders ("1M context window" and "context window 1M").

**CrawlAll**: runs the five crawlers, keeps old data when a crawl or parse fails, writes each provider csv and combines them.

**TokenTallyApp**: the menu, `./run.sh data aakriti` shows only Aakriti's options.

**Experiments**: measures our structures against the plain way on the real data.

Likely questions:
- Why a trie and not a list? A list checks every word, the trie only the prefix, about 30 times faster on our words.
- How are ties in completion ordered? Count first, then a to z.
- Z.ai data quality: only 5 pages because the pricing page links to few model pages, so 19 of 22 rows have no context window.

### 3.5 Khem Raj Adhikari: xAI, search frequency, html cleaning (+ shared HtmlTable, WebCrawler, Fetcher, RobotsTxtChecker)

**XaiCrawler**: starts at `docs.x.ai/developers/pricing`, follows `/developers/models`.

**XaiParser**, top to bottom: a text table with a context column, a short context price and a long context price (200k and above). A separate table gives the batch discount (20 percent) for a list of models. Grok 4.7 fast has its own small table with below and above 200k rows.

**HtmlCleaner**: removes script, style, svg, nav, header, footer, head, turns block tags into new lines and the rest into spaces, decodes entities, one pass O(n). AI Studio keeps its text inside noscript, so if almost nothing is left it tries again keeping that. `tables()` reads every table with the heading above it and the tab it is in.

**SearchFrequency**: hash map search → count, saved to a file after every search so it survives a restart, a tree map sorts the top list. Broken lines in the file are skipped, the methods are synchronized.

**WebCrawler, Fetcher, RobotsTxtChecker**: see 2.1.

Likely questions:
- Why save after every search? A crash loses nothing. It costs about 100 microseconds.
- What if the html is never closed? The text is still kept.
- xAI data quality: no page lists the max output, so 15 of 15 rows are empty there. Context windows are found for 14 of 15.

## 4 hard questions

| question | answer |
|---|---|
| Did you use AI? | Yes, some code was written with an AI assistant, it says so in the report. Each of us reviewed and tested our part and can explain it |
| Your proposal said jsoup, why not? | We wanted no libraries in the core, so we wrote `HtmlCleaner` ourselves |
| Why is the git history one author? | Say how your group worked honestly |
| Why only 20 pages per provider? | to be polite to the sites and keep a crawl near one minute, the cost is missing context windows for Gemini |
| Can you change something now? | be ready: change the spell checker distance from 2 to 1, add a token format to the regex, change the crawl delay, then run `./test.sh` |
| What would you do next? | more pages for Gemini, link based ranking, more price history |
