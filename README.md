# TokenTally AI

COMP 8547 Advanced Computing Concepts, Fall 2026, Group 10.

TokenTally AI crawls the official pricing pages of five AI providers (OpenAI, Google Gemini, Anthropic Claude, Z.ai and xAI Grok), puts every model price in one format, and lets you search, compare and work out what a workload will cost per month.

## Team

| Member | Provider | Features | Extra feature (web tab) |
|---|---|---|---|
| Nishan Giri | Anthropic Claude | spell checking, workload cost calculator, web api and page | Cost calculator |
| Abhinav Pandey | OpenAI | inverted indexing, frequency count, web api and page | Models (model card, free models, warnings) |
| Shrijana Karki | Google Gemini | page ranking, data validation | About the data |
| Aakriti Mainali | Z.ai | word completion, finding patterns | Compare |
| Khem Raj Adhikari | xAI Grok | search frequency, html cleaning | Price history |

The slides are `docs/slides/TokenTally_AI_Presentation.pptx` (made by `docs/slides/make_slides.js`). Every java class has a Javadoc header with an `@author` tag for each owner, and every javascript file and `index.html` has an `@author` comment. The list by member is in `submission/FILES.md`. Run `submission/build.sh` to make the upload files (source as `.java` and `.txt`, a zip, the report and the slides).

## For the defense

- `core` is every member's code in plain Java (only the JDK). It runs without Spring Boot: `./run.sh cli` or `./run.sh cli <member>` (nishan, abhinav, shrijana, aakriti, khem) for one member's options.
- `api` is a separate Spring Boot module by Abhinav and Nishan that serves the web page and calls the same `core`. It is not a required feature.
- Each provider's parser writes its own `data/prices/<provider>.csv` with the same 14 columns. `DataStore.combine()` joins them into `data/prices.csv` and refuses a file with other columns.
- The web page works like a product: every algorithm sits inside a feature a user needs, nothing is shown only to prove an algorithm (see "Where each feature is on the web page" below). A live crawl can be stopped with **Stop**.
- `submission/build.sh` makes the upload: `source_java` and `source_txt` by member (from the `@author` lines) and `presentation_code` with every file side by side. The report, the slides and the algorithm map are Google files (links below).
- [Algorithm map](https://docs.google.com/document/d/1d6q5d5kYU4q2b7EF9QFdKRDLxsTsFBLodDeECwIB8Ik/edit) (Google Docs): every feature, its algorithm, the method, the cost, where a user sees it, how a request gets there, and answers to defence questions. Start here.
- [Report](https://docs.google.com/document/d/1FDkJXcxhNWvk8NMM_g7rYsl5jxweAYa0YJYrL1FvOlE/edit) (Google Docs) and [slides](https://docs.google.com/presentation/d/1lNQZib9RCbf-vEeV2vP0XiwL14EpFCA90EWxNp3m5vE/edit) (Google Slides).
- `docs/repo-guide.pdf`: where everything is in the repository and where each member's code is.
- `docs/defense-prep.pdf`: the 10 minute plan where everyone speaks, and the answers to the questions we expect.

## Folders

One Maven build (`pom.xml` at the top) with three modules:

- `core` plain java back end. All the features live here. Only the jdk is used, no libraries.
- `cli` the command line menu. Uses `core`.
- `api` spring boot app. Uses `core` and serves the web page from `api/src/main/resources/static/`: `index.html` (markup), `css/theme.css` (shadcn style colours: pastel lavender primary, pastel mint secondary, light and dark), `js/` (one plain javascript module per tab) and tailwind saved as `tailwind.js`. No node, no build step and no internet needed.
- `data` the saved crawl (prices, page text, raw pricing html, price history), shared by `cli` and `api`.
- `docs` our proposal, the requirements in our own words, the plan and the report draft.

You need java 17 or newer. Maven does not need to be installed: `mvnw` (Mac and Linux) and `mvnw.cmd` (Windows) download it the first time.

## How it works

The data goes through the same steps for every provider:

```
crawler (queue + hash set) -> html cleaner -> parser per provider
  -> data store (csv + text files) -> engine -> features
  -> menu (cli Menu) or spring boot page (api)
```

| Part | How it works | Data structure and cost |
|---|---|---|
| crawler | breadth first search from the pricing page, follows only the links each provider allows, depth 2, at most 20 pages, 400 ms wait, robots.txt checked, urls cleaned first | queue and hash set, O(pages + links) |
| html cleaner | removes scripts, styles, svg and tags, keeps plain text with single spaces | one pass, O(n) |
| parsers | one per provider because every page is built differently, all fill the same `ModelPrice` (dollars per million tokens, -1 means not listed) | tables and regex |
| inverted index | word to page to list of positions, also gives phrase search | hash map, add O(words), lookup O(1) average |
| frequency count | counts a word on a page with Boyer-Moore and KMP and shows how many characters each one compared | KMP O(n + m), Boyer-Moore skips ahead |
| spell checking | edit distance between the typed word and the known words, best few kept, search is repeated with the best suggestion | dp table O(a x b) and a heap |
| word completion | letters are stored in a tree with a count on each word, the most used words under a prefix come first | trie and a heap |
| search frequency | counts every search and saves the counts to a file | hash map, tree map for the top list |
| page ranking | score is how often the keywords show up, a tie goes to the page with more different keywords | heap keeps the best k, O(n log k) |
| data validation | regex checks for search words, token amounts (2M, 500K), percents and money, and sanity checks on crawled prices | regex |
| finding patterns | regex finds prices, context sizes, dated prices, long context limits, model ids and free offers | regex |
| cost calculator | monthly cost = days x (uncached input x input price + cached input x cached price + output x output price) / 1 million, long prices when one request is big enough, batch or flex tiers only when batch is fine | heap keeps the cheapest k, O(n log k) |
| price history | every crawl writes a dated line to `data/price_history.csv` when a price is new or different | append only log, hash map of last prices |

### The menu and what it prints

Search with a typo (option 1), the spell suggestion and the ranked pages:

```
loading data from data ...
TokenTally AI  |  195 model prices  |  81 pages  |  4718 words

1
> search for: gemnii
searched 3 time(s) so far
"gemnii" not found. did you mean: gemini genie genai
showing results for "gemini"
pages ranked by how often the words show up:
 1. 183  https://aistudio.google.com/docs/pricing (1 keyword(s))
 2. 18   https://aistudio.google.com/docs/models/gemini-3.1-pro-preview (1 keyword(s))
 3. 16   https://aistudio.google.com/docs/models/gemini-3.5-flash-lite (1 keyword(s))
 4. 16   https://aistudio.google.com/docs/models/gemini-4-argon (1 keyword(s))
 5. 15   https://aistudio.google.com/docs/models/gemini-3.1-flash-lite (1 keyword(s))
 6. 15   https://aistudio.google.com/docs/models/gemini-3.6-flash (1 keyword(s))
 7. 12   https://aistudio.google.com/docs/models/gemini-4-hydrogen (1 keyword(s))
 8. 11   https://aistudio.google.com/docs/models/gemini-3.1-flash-live-preview (1 keyword(s))
 9. 11   https://aistudio.google.com/docs/models/gemini-3.5-transcribe (1 keyword(s))
10. 11   https://aistudio.google.com/docs/models/gemini-4-carbon (1 keyword(s))
```

Bad input is stopped with a short message:

```
loading data from data ...
TokenTally AI  |  195 model prices  |  81 pages  |  4718 words

1
> search for: @@@bad
input problem: use letters, digits, spaces, dots and dashes only (max 60 chars)
```

Word completion (option 2):

```
loading data from data ...
TokenTally AI  |  195 model prices  |  81 pages  |  4718 words

2
> start of a word: claude-op
claude-opus-5-5, claude-opus-4-8, claude-opus-5, claude-opus-4-6, claude-opus-4-7, claude-opus-4-5, claude-opus-4-5-20251101
```

Cost calculator (option 8), 2M input and 500K output tokens a day, 20 percent cached, 250K requests, budget 500 dollars:

```
loading data from data ...
TokenTally AI  |  195 model prices  |  81 pages  |  4718 words

8
> input tokens per day (like 2M or 500K): 2M
output tokens per day: 500K
share of input that hits the cache in percent (enter for 0): 20
is batch processing fine? (y/n): n
tokens in one request (enter to skip): 250K
smallest context window you need (enter to skip): 
monthly budget in $ (enter for no limit): 500
only one provider? (enter for all): 
cheapest models for this workload, per month:
 1. glm-4.5-flash                      zai        $      0.00  (input $0.00, cached $0.00, output $0.00) standard, free
 2. glm-4.6v-flash                     zai        $      0.00  (input $0.00, cached $0.00, output $0.00) standard, free
 3. glm-4.7-flash                      zai        $      0.00  (input $0.00, cached $0.00, output $0.00) standard, free
 4. glm-ocr                            zai        $      2.25  (input $1.44, cached $0.36, output $0.45) standard, no cache price
 5. glm-4-32b-0414-128k                zai        $      7.50  (input $4.80, cached $1.20, output $1.50) standard, no cache price
 6. glm-4.6v-flashx                    zai        $      7.97  (input $1.92, cached $0.05, output $6.00) standard
 7. glm-4.7-flashx                     zai        $      9.48  (input $3.36, cached $0.12, output $6.00) standard
 8. gemini-2.5-flash-lite              gemini     $     10.92  (input $4.80, cached $0.12, output $6.00) standard
 9. glm-5.3-flash                      zai        $     15.06  (input $7.20, cached $0.36, output $7.50) standard, context 1000k
10. gemini-2.5-flash-image             gemini     $     18.59  (input $14.40, cached $3.60, output $0.59) standard, no cache price
```

Live crawl of the five providers (option 12, `./run.sh crawl` or the button on the About the data tab, about one minute). The terminal shows every page while it is fetched, one line each: the provider, the page number out of the limit of 20, the depth, how many links are waiting in the queue and the url. A page that is not crawled shows `skipped` and the reason (robots.txt, a 404). When a provider is done it prints a summary line. The button on the web page prints the same lines in the terminal where `./run.sh web` runs. The summary lines look like this:

```
openai crawled 19 pages
gemini crawled 20 pages
anthropic crawled 20 pages
zai crawled 5 pages
  http 404 for https://docs.z.ai/guides/llm/base-ui-disable-scrollbar
  http 404 for https://docs.z.ai/guides/vlm/base-ui-disable-scrollbar
xai crawled 17 pages
parsed 194 model prices
```

Price history (option 13), the log starts at the first run so changes show after a later crawl:

```
loading data from data ...
TokenTally AI  |  195 model prices  |  81 pages  |  4718 words

13
> 196 price lines in the log, 0 price changes
no price has changed yet, crawl again later to see changes
   2026-11-26  new  openai     gpt-6.2-astra-healthcare       fast      input $16  output $80
   2026-11-26  new  openai     gpt-6.2-astra-healthcare       standard  input $8  output $40
```

The build check (`./run.sh check`, class `core/src/test/java/tokentally/BuildCheck.java`) loads the saved data and calls every feature once. It runs offline on a copy of `data`, never crawls, and stops the build with the name of the feature that failed:

```
ok   load saved data
ok   web crawler (robots.txt and links)
ok   html parsers (five providers)
ok   inverted index
ok   frequency count (kmp and boyer moore)
ok   spell checking
ok   word completion
ok   page ranking and search frequency
ok   data validation
ok   finding patterns
ok   workload cost calculator
ok   catalog (model card, compare, free models, warnings)
ok   price history
ok   error handling demo
ok   experiments
build check passed
```

## Error handling and experiments

Every member's features are checked with bad, odd and extreme inputs. The program must give a clear message or a safe result and never crash. There are 54 cases (empty text, null, symbols, huge numbers, damaged files, no connection, many threads at once) and all are handled. You can run them in three ways, and the same cases are in `docs/what-if-questions.md` with the answers for the Q&A.

```
./run.sh cli nishan        # menu with only Nishan's options (abhinav, shrijana, aakriti, khem work too)
```

- menu option 18 runs the bad input cases, option 19 runs the measured experiments, option 20 lets you pick one situation (the exit option is now 21)
- the web page has the code for the Error handling and Experiments tabs, but both are hidden from the tab bar for now (see `TABS` in `js/main.js`)
- `./run.sh check` fails if any case crashes

What the program does with bad input:

- the web page marks the wrong field and says what is wrong under it
- anything else shows a message in the corner, never a stack trace
- the api answers a wrong value with 400 and a plain sentence, an unexpected problem with a short 500 message
- a damaged data file loses only the damaged rows, a failed crawl never wipes the saved data
- a request that times out or gets http 429 or 5xx is tried once more

The experiments compare our data structures with the plain way, measured on the real data (the numbers change a little on every run):

| member | experiment | result |
|---|---|---|
| Abhinav | inverted index against reading all 81 pages | thousands of times faster |
| Abhinav | Boyer-Moore against KMP, characters checked on 5 words | about 4.6 times fewer for Boyer-Moore |
| Nishan | edit distance for 8, 16 and 32 letters | grows like the a x b table |
| Nishan | heap against sort for the 5 best suggestions and the cheapest 10 prices | about the same at our size, the heap wins on much bigger data |
| Shrijana | ranking with 1 and 4 keywords | about twice as long, not four times |
| Shrijana | regex check of a good and a bad amount | a bad value is rejected faster |
| Aakriti | trie against scanning every word | about 30 times faster |
| Aakriti | 6 regex patterns on all pages | about 170 ms |
| Khem | cleaning the 5 saved pages | about 10 ms for every 100 thousand characters |
| Khem | saving the history file after every search | about 100 microseconds per search |

![error handling tab](docs/report/figures/ui-errors.png)

![field error on the calculator](docs/report/figures/ui-field-error.png)

![experiments tab](docs/report/figures/ui-experiments.png)

### "What if I ..." in the menu

Menu option 20 lists the situations of each member as numbers. You pick one and it prints what you type, the result and what the program says. The hidden Error handling tab on the web page shows every case and has a "Try to break it yourself" form.

The menu print of the same cases (option 18, shortened to the first member):

```
running bad, odd and extreme inputs through every feature ...

== Nishan Giri
ok  spell checking / empty word  [(nothing)]
      -> no suggestions, nothing crashed
ok  spell checking / missing word (null)  [null]
      -> treated as unknown, no suggestions: 0
ok  spell checking / nonsense word  [qzxqzxqzx]
      -> nothing close enough, the page says so
ok  spell checking / very long word  [a x 1000]
      -> 0 suggestions in 1 ms (long words are skipped by the length check)
ok  spell checking / typo of a model name  [claude-opus-5-6x]
      -> suggests claude-opus-5-5
ok  cost calculator / token amount with words  [2 million]
      -> "2 million" is not a valid amount for input tokens per day, use 2M, 500K or 1,000,000 (not above 1000 trillion)
ok  cost calculator / token amount far too big  [999999999999B]
      -> "999999999999B" is not a valid amount for input tokens per day, use 2M, 500K or 1,000,000 (not above 1000 trillion)
ok  cost calculator / negative token amount  [-500K]
      -> "-500K" is not a valid amount for input tokens per day, use 2M, 500K or 1,000,000 (not above 1000 trillion)
ok  cost calculator / cached share above 100 percent  [150]
      -> the cached share must be a number from 0 to 100 percent
ok  cost calculator / budget nobody can meet  [$0.01 a month, no free models]
      -> no model fits, the page says to raise the budget
ok  cost calculator / context window nobody has  [minimum 100M tokens]
      -> no model fits, models with an unknown context are not guessed
ok  cost calculator / zero workload  [0 input, 0 output]
      -> enter some input or output tokens, a workload of zero costs nothing

== shared parts
ok  crawler / url that is not a url  [ht!tp://bad url]
      -> rejected: bad url ht!tp://bad url
ok  crawler / server that is not there  [http://localhost:1/]
      -> the crawl logs it and goes on: no connection for http://localhost:1/ (tried twice)
ok  parsers / page that is not a pricing page  [<html><body>hello</body></html>]
      -> 0 prices found, no crash
ok  parsers / empty and broken html  [(nothing) and <table><tr><td>]
      -> 0 and 0 prices found, no crash
ok  saved data / damaged prices.csv  [one good row, one broken number, one short row]
      -> 1 good row loaded, 2 damaged rows skipped
ok  saved data / data folder that does not exist  [/no/such/folder]
```

## Screenshots

Cost calculator, cheapest models per month for a workload:

![cost calculator](docs/report/figures/web-calculator.png)

Search with a spell suggestion, ranked pages and a frequency count (older screenshots: the page now looks as described in "Where each feature is on the web page"):

![search](docs/report/figures/web-search.png)

![frequency count](docs/report/figures/web-frequency.png)

Word completion while typing:

![word completion](docs/report/figures/web-completion.png)

Models with a model card, and compare:

![models](docs/report/figures/web-models.png)

![compare](docs/report/figures/web-compare.png)

Price history. The button shows an example, those two changes are made up and are not real prices:

![price history](docs/report/figures/web-history.png)

Insights, free models, price warnings and patterns found with regex (older screenshots, see the table below):

![insights](docs/report/figures/web-insights.png)

![patterns](docs/report/figures/web-patterns.png)

The full report with numbered figures is in `docs/report/TokenTally_AI_Report.docx`.

### Where each feature is on the web page

| Feature | Where a user meets it |
|---|---|
| Workload Cost Calculator | Cost calculator tab |
| Data Validation | every form and the search box refuse bad input with a short message; About the data tab: data check per provider |
| Word Completion | suggestions while typing in Search and in the Compare box |
| Spell Checking | Search: "did you mean", and the search runs again with the best suggestion |
| Inverted Indexing | behind Search (word lookups); the "exact phrase" badge on a pricing page comes from phrase search by positions |
| Page Ranking | Search: "Official pricing pages", the pages that say the most about the search come first |
| Search Frequency | Search: the "Popular" buttons under the box (searches with a typo are left out) |
| Frequency Count | Models: the model card's "Read more" links, the pages that name the model most (Boyer-Moore, KMP) |
| Finding Patterns | Models: the model card's "Price notes" (long prompt limits, dated prices, limited-time free offers) |
| Web Crawler, HTML Parser | every price; About the data: the pages we read and "Read the pricing pages again" |
| comparison, model card, free models, warnings | Compare tab; Models tab (click a model; the first menu shows all prices, free models or price warnings) |

The character comparison counts and timings are on the Experiments tab, and the 54 error cases on the Error handling tab (both hidden from the tab bar; add them back to `TABS` in `js/main.js` for the demo).

## Run it in Eclipse

Use "Eclipse IDE for Enterprise Java and Web Developers" (it has Maven built in).

1. File > Import > Maven > Existing Maven Projects, pick the top folder of the repo. Eclipse finds `core`, `cli` and `api`. If a red error stays, right click a project > Maven > Update Project.
2. Menu: open `cli/src/main/java/tokentally/cli/Menu.java`, right click > Run As > Java Application. The menu shows in the console and uses the saved data in `data`. Pick option 12 to crawl the live pages again.
3. Web page: open `api/src/main/java/tokentally/api/ApiApplication.java`, right click > Run As > Java Application, then open http://localhost:8080.
4. Build check: open `core/src/test/java/tokentally/BuildCheck.java` and Run As > Java Application. It prints `build check passed` or the feature that failed.

Eclipse runs each project from its own folder, so the data is found at `../data`.

## Run it from the terminal

From the top folder of the repo. Mac or Linux:

```
./run.sh cli               # menu
./run.sh check             # build everything and run the build check
./run.sh web               # web page on http://localhost:8080
./run.sh crawl             # crawl the five pricing sites again (about a minute)
```

Windows (command prompt, needs the jdk on the path):

```
run.bat cli                & menu
run.bat check              & build everything and run the build check
run.bat web                & web page on http://localhost:8080
run.bat crawl              & crawl the five pricing sites again
```

If port 8080 is busy, set another port first: `SERVER_PORT=8090 ./run.sh web` (on Windows: `set SERVER_PORT=8090` first).

The web page needs no internet, the back end works offline with the saved data. Only the crawl and the first Maven download need internet.

Starting the menu or the web page only reads the saved data, it never crawls and never writes a file. If the `data` folder is missing it stops with a message that says where it looked. A crawl (menu option 12, the "Crawl the live pages again" button or `./run.sh crawl`) is the only thing that changes the saved data. While a crawl runs, searches keep using the old data, the new data is switched in at once when the crawl is done.

## Price history

Every time the data is crawled, `data/price_history.csv` gets a new line for each price that is new or different. The first line of a model is its first price, the next lines are changes. The menu (option 13) and the "Price history" tab show what moved and by how many percent. Crawl again on another day to see real changes.

## Where each feature lives

Every feature has its own package in `core/src/main/java/tokentally`:

| Feature | Files |
|---|---|
| web crawler | `crawler/WebCrawler`, `crawler/Fetcher`, `crawler/RobotsTxtChecker`, `crawler/CrawlAll`, `provider/<name>/*Crawler` |
| html parser | `parser/HtmlCleaner`, `parser/HtmlTable`, `provider/<name>/*Parser` |
| providers | `provider/Providers` (the one list of crawler and parser pairs), `provider/openai`, `gemini`, `anthropic`, `zai`, `xai` |
| spell checking | `spellcheck/SpellChecker`, `spellcheck/EditDistance` |
| word completion | `completion/Trie`, `completion/WordCompleter` |
| frequency count | `frequency/FrequencyCounter`, `frequency/BoyerMoore`, `frequency/KMPMatcher`, `frequency/WholeWord` |
| search frequency | `searchfrequency/SearchFrequency` |
| page ranking | `ranking/PageRanker`, `util/Heap` |
| inverted indexing | `index/InvertedIndex`, `index/Tokenizer` |
| data validation | `validation/InputValidator` |
| finding patterns | `patterns/PatternExtractor` |
| cost calculator | `cost/Workload`, `cost/WorkloadParser` (form text to a workload), `cost/Recommender`, `cost/CostCalculator` |
| price history | `storage/PriceHistory` |
| saved data | `storage/DataStore` |
| error handling demo and experiments | `demo/ErrorDemo`, `demo/Experiments` |
| search (spell check + ranking + search count together) | `search/SearchService` |
| model list, model card, free models, warnings | `catalog/Catalog` |
| compare | `catalog/Comparison` |
| price checks on crawled data | `validation/PriceChecks` |
| loaded data | `app/Snapshot` (everything built from one load or crawl), `app/SnapshotBuilder` |
| menu (`cli/src/main/java/tokentally/cli`) | `Menu` (options and loop), `commands/` (one class per feature, for example `CostCommand`, `SpellCheckCommand`); `app/Engine` in core is the entry point that hands each request to its feature |
| web api (`api/src/main/java/tokentally/api`) | one controller per tab: `CostController`, `SearchController`, `CatalogController`, `CompareController`, `HistoryController`, `InsightsController`, `DemoController`; `ApiErrors` turns every error into a short message; `dto/` has the request and response records |
| build check (`core/src/test/java/tokentally`) | `BuildCheck` loads the saved data and calls every feature once |
