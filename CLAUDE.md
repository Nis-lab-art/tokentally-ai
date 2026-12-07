# CLAUDE.md

TokenTally AI. COMP 8547 (Advanced Computing Concepts) Group 10 course project. It crawls the pricing pages of five AI providers, puts every model price into one format, and offers search, compare and a monthly workload cost calculator. **This is a course on algorithms:** every assigned feature must show a standard algorithm that we implement ourselves.

Read this whole file before changing code. The rules in "Strict rules" are not optional.

## Status

The structural refactor on the branch `refactor/architecture` is finished: **phases 0 to 6 are done** (see "Target architecture" and "Refactor plan"). Next are the feature-level fixes listed under "Refactor plan". Check `git log` and the tree before you assume something is finished.

## Team and assigned features (from the project proposal)

These are the source of truth for ownership. The **algorithm column is a contract**: do not replace it with a library call or a different algorithm.

| Feature | Owner | Algorithm / data structure (must stay) | Classes (package under `core/src/main/java/tokentally`) |
|---|---|---|---|
| Web Crawler | all members, one provider each | BFS with a queue + hash set of seen URLs; robots.txt check | `provider/openai/OpenAICrawler` Abhinav Pandey, `provider/gemini/GeminiCrawler` Shrijana Karki, `provider/anthropic/AnthropicCrawler` Nishan Giri, `provider/zai/ZaiCrawler` Aakriti Mainali, `provider/xai/XaiCrawler` Khem Raj Adhikari |
| HTML Parser | each member parses their own site | hand-written tag scanning + `java.util.regex` (no HTML library) | `provider/<name>/<Name>Parser`, next to each crawler (same owners as the crawlers) |
| Spell Checking | Nishan Giri | Levenshtein edit distance (DP table, O(a·b)) + min heap for the best suggestions | `spellcheck/SpellChecker`, `spellcheck/EditDistance` |
| Word Completion | Aakriti Mainali | trie with a count per word + heap for the most frequent completions | `completion/Trie`, `completion/WordCompleter` |
| Frequency Count | Abhinav Pandey | KMP (LPS table) and Boyer-Moore (bad character + good suffix), both counting character comparisons | `frequency/FrequencyCounter`, `frequency/KMPMatcher`, `frequency/BoyerMoore`, `frequency/WholeWord` |
| Search Frequency | Khem Raj Adhikari | hash map of counts, tree map for the top list, saved to a file | `searchfrequency/SearchFrequency` |
| Page Ranking | Shrijana Karki | keyword occurrence score, max heap, ties broken by number of distinct keywords | `ranking/PageRanker` |
| Inverted Indexing | Abhinav Pandey | hash map word → page → list of positions; phrase search by positions | `index/InvertedIndex`, `index/Tokenizer` |
| Data Validation (regex) | Shrijana Karki | `java.util.regex` patterns | `validation/InputValidator` |
| Finding Patterns (regex) | Aakriti Mainali | `java.util.regex` patterns | `patterns/PatternExtractor` |
| **Workload Cost Calculator** (main feature) | Nishan Giri | monthly cost formula + min heap for the cheapest models | `cost/Workload`, `cost/CostCalculator`, `cost/Recommender` |
| Extra feature: Models tab (model list, model card, free models, warnings) | Abhinav Pandey | plain filtering; the model card uses his frequency count | `catalog/Catalog` |
| Extra feature: Compare tab | Aakriti Mainali | plain filtering; "did you mean" uses her trie | `catalog/Comparison` |
| Extra feature: About the data tab | Shrijana Karki | her price checks (data validation) | `validation/PriceChecks` |
| Extra feature: Price history | Khem Raj Adhikari | hash map of last prices, append-only file | `storage/PriceHistory` |

Shared building block: `util/Heap` (binary heap, Nishan Giri) is used by spell checking, word completion, page ranking and the cost calculator, all through `Heap.top(items, k, bestFirst)` (keeps at most k items, O(n log k); decided 2026-12-03). Each feature only writes its own comparator. The algorithm map (a Google Doc, linked from the README) maps every feature to its classes, methods, cost, UI place and call path: keep it in step when a feature changes.

### Owners of code the proposal does not name

- Shared crawler and parser tools (`WebCrawler`, `Fetcher`, `RobotsTxtChecker`, `Crawler`, `CrawlAll`, `HtmlTable`, `PriceParser`, `Prices`, `Provider`, `Providers`): all five members, because the proposal gives Web Crawler and HTML Parser to "all members".
- Extra features, one per member, each linked to that member's proposal feature (decided 2026-12-03). The owner owns every file of the feature alone:
  - Cost calculator, Nishan Giri: `cost/*`, `CostController`, `calculator.js`, `CostCommand`.
  - Models tab, Abhinav Pandey: `Catalog`, `CatalogController`, `models.js`, `CatalogCommand`.
  - Compare tab, Aakriti Mainali: `Comparison`, `CompareController`, `compare.js`, `CompareCommand`.
  - About the data tab, Shrijana Karki: `PriceChecks`, `InsightsController`, `insights.js`.
  - Price history, Khem Raj Adhikari: `PriceHistory`, `HistoryController`, `history.js`, `HistoryCommand`.
- Everything else (`Engine`, `DataStore`, `ModelPrice`, `Page`, `Heap`, `ErrorDemo`, `Experiments`, CLI, api, `index.html`): keep the owner named in the file's current `// owner:` line.
- Classes split out of another class carry that class's owner: `Snapshot`, `SnapshotBuilder`, `SearchService`, `Catalog` came from `Engine` (Abhinav Pandey); the api controllers, `ApiErrors` and the `dto/` records came from the old `TokenTallyController` (Abhinav Pandey, Nishan Giri). Exceptions, because they belong to a proposal feature: `PriceChecks` (Data Validation, Shrijana Karki) and `WorkloadParser` (Workload Cost Calculator, Nishan Giri).
- CLI: `Menu` is Aakriti Mainali's (she owned `TokenTallyApp`). Each command class takes the owner the team gave its menu option: `CostCommand`, `SpellCheckCommand` Nishan Giri; `FrequencyCommand`, `IndexCommand`, `CatalogCommand` Abhinav Pandey; `ValidationCommand` Shrijana Karki; `CompletionCommand`, `PatternsCommand`, `CompareCommand` Aakriti Mainali; `SearchFrequencyCommand`, `HtmlCleanerCommand`, `HistoryCommand` Khem Raj Adhikari. Options marked "all" (`SearchCommand`, `CrawlCommand`, `DemoCommand`) list all five members.
- `HtmlCleaner` is Khem Raj Adhikari's: the proposal gives him HTML cleaning (as in the proposal and the slides, set 2026-12-02).
- Never guess an owner. If a new class has no clear owner, ask.

## Commands

Run from the repo root. Needs JDK 17+. Maven is not on this machine's PATH: always use the wrapper (`./mvnw`, `mvnw.cmd`). Do not ask the user to install anything. Add `-o` (offline) when the network is unavailable; the needed artifacts are cached in `~/.m2`.

```sh
./run.sh check                 # ./mvnw -q verify: builds core, cli, api and runs BuildCheck (must pass after every change)
./run.sh cli [member]          # CLI menu on the saved data
./run.sh web                   # web app on http://localhost:8080
./run.sh crawl                 # live crawl, rewrites data/ (never run this during a refactor)
```

Windows: `run.bat check | cli | web | crawl`. Every module runs from its own folder, so the data folder is `../data` (also in `api/src/main/resources/application.properties`).

## Strict rules

### 1. Algorithms (the point of the course)
- Every feature in the table above uses the algorithm listed there, written by us. Do not swap one in from a library.
- Not allowed in feature code: `java.util.PriorityQueue` (use `util/Heap`), `Collections.sort` / `List.sort` / `Arrays.sort` in ranking, recommendation or completion (the heap does the ordering), `String.indexOf` / `contains` / regex in place of KMP or Boyer-Moore for frequency counting, any Levenshtein or fuzzy-match library, jsoup or any HTML parser library, Lucene or any search library.
- Allowed as building blocks: JDK collections (`HashMap`, `HashSet`, `TreeMap`, `ArrayList`, `ArrayDeque`), `java.util.regex` (it *is* the algorithm for the two regex features and is fine for the parsers), `java.net.http.HttpClient`.
- Keep the measurement hooks: `KMPMatcher.comparisons`, `BoyerMoore.comparisons`. The experiments and the UI show them.
- A refactor must not change any algorithm's behaviour or complexity. Moving or renaming is fine; rewriting the logic is a separate, explicit task.

### 2. Names stay within the project scope
- Use the vocabulary of this project and the proposal: provider, model, price, tier, page, workload, token, prefix, suggestion, keyword, crawl, snapshot. A reader should know what the name means in TokenTally.
- Feature classes keep the names that match the proposal and report (`SpellChecker`, `EditDistance`, `WordCompleter`, `Trie`, `KMPMatcher`, `BoyerMoore`, `InvertedIndex`, `PageRanker`, `SearchFrequency`, `InputValidator`, `PatternExtractor`, `CostCalculator`, `Recommender`, `Workload`). Do not rename them.
- Do not rename any existing class unless a refactor phase requires it. Keep `Engine`, `CrawlAll`, `DataStore`, `Prices`.
- No generic names: `Manager`, `Helper`, `Utils`, `Impl`, `Processor`, `Handler` (except Spring's required names), `Data`, `Info`, `Thing`, `Foo`, `temp`, `obj`, `stuff`, `result2`.
- Variables in new or changed code get domain names (`price`, `page`, `workload`, `suggestion`, `prefix`). Short names are fine only for loop indexes and math (`i`, `j` in the DP table, `m`/`n` lengths).
- No names, packages or concepts from outside this project (no `com.example`, no other apps' terms, no framework names we do not use). The base package is `tokentally`.
- New classes introduced by the refactor are limited to: `Provider`, `Providers`, `Snapshot`, `SnapshotBuilder`, `SearchService`, `Catalog`, `Comparison`, `PriceChecks`, `WorkloadParser`, `ApiErrors`, the per-feature controllers and CLI commands, and the request/response records. Anything else: ask first.

### 3. Dependencies
- `core` uses the JDK only. No third-party libraries, ever.
- `api` uses only `spring-boot-starter-web`. `cli` depends only on `core`.
- Build-only Maven plugins are fine (wrapper, exec, spring-boot). Ask before adding any runtime dependency.
- Frontend: no npm, no Node, no CDN, no build step. Tailwind stays as the saved local `tailwind.js`. A chart library, if ever needed, is one saved file next to it.

### 3b. Frontend look (shadcn style)
- Colours come only from the tokens in `static/css/theme.css`, used through the Tailwind names (`bg-primary`, `text-primary-foreground`, `bg-secondary`, `text-muted-foreground`, `bg-card`, `border`, `bg-accent`, `bg-warning`, `text-destructive`, `text-link`). Do not write raw Tailwind colours (`indigo-600`, `zinc-500`, ...) or `dark:` variants for themed parts; the tokens switch for dark mode.
- Primary is pastel lavender (`#C4B5FD`, text `#2E1065`): main buttons, active tab, focus ring, best pick, cost bars. Secondary is pastel mint (`#BBF7D0`, text `#14532D`): secondary buttons ("count", "show example"), "answered safely" boxes.
- Reuse the component classes in `index.html` (`btn`, `btn-secondary`, `btn-outline`, `btn-sm`, `inp`, `lab`, `box`, `table-wrap`, `th`, `td`, `tabs-list`, `tab-trigger`, `menu`, `menu-item`, `note`, `alert` + `alert-ok`/`alert-warn`, `badge`, `link`, `empty`) instead of long class lists.
- Provider dots and member colours are fixed identity colours, not theme colours.
- Every JS file starts with a JSDoc header with `@author`; `index.html` with an HTML comment header.
- The web page works like a product (decided 2026-12-02): no backend log, no ranking scores, no comparison counts, no "searched N times". Each algorithm shows up inside a feature (README, "Where each feature is on the web page"). The Insights tab is called "About the data" (id `insights`).
- The "What if I..." buttons were removed from the web tabs on purpose. The menu keeps option 20 and the Error handling tab keeps the 54 cases and the "Try to break it yourself" form. The Error handling and Experiments tabs are hidden from the tab bar on purpose (the user decided on 2026-11-28); their code stays, and `TABS` in `js/main.js` shows them again. Do not add the buttons back unless asked.

### 4. Testing
- **No unit tests.** Do not add JUnit, Mockito, AssertJ or test classes per feature.
- One simple build check is enough: `core/src/test/java/tokentally/BuildCheck.java` loads the saved data and calls every feature once. It prints `build check passed` or the failing feature and exits non-zero on failure. It works offline, never crawls, and runs on a temp copy of `data/` so the saved searches do not change. When a feature is added, add one step for it there.
- After every change: the build compiles and the build check passes. Report failures with the real output.

### 5. Authorship
- Every class gets a Javadoc header with `@author` (one tag per owner, full names as in the team table):
  ```java
  /**
   * Levenshtein edit distance with a dynamic programming table.
   *
   * @author Nishan Giri
   */
  ```
- Owners come from the team table above, never from git history and never guessed.
- Any class that is created or rewritten gets the Javadoc header (and Javadoc on public members that need a comment) right away. The old `// owner:` lines are gone; do not add new ones.
- Comments above public classes, methods and fields are Javadoc (`/** ... */`, full sentences). `//` comments are only for notes inside a method body.
- Check Javadoc with the JDK linter after writing it: `javac -Xdoclint:all,-missing` must report nothing for the changed files.
- In `index.html` and other non-Java files, use a comment header (`<!-- @author ... -->`).

### 6. Refactoring
- Work on a branch (`refactor/architecture`), never directly on `main`.
- Behaviour-preserving: same API URLs and JSON field names, same CLI menu options and output, same saved data format.
- Move files with `git mv` so history follows them.
- One phase at a time. The build and the check pass at the end of each phase.
- Commit or push only when the user asks.

### 7. Crawling and data
- Be polite: robots.txt is always checked, at most 20 pages and depth 2 per provider, at least 400 ms between requests, the `TokenTallyBot` user agent.
- Never crawl in the build check, at startup or during a refactor. Use the saved data.
- Do not hand-edit `prices.csv`, `pages/` or `raw/`. They come from the crawl. `price_history.csv` is append-only.
- A failed crawl must never wipe saved data (`CrawlAll` keeps old data when a fetch or parse finds nothing).

### 8. Errors and input
- Bad user input: throw `IllegalArgumentException` with a short plain sentence that says what to type instead (match the existing tone, e.g. `use 2M, 500K or 1,000,000`).
- API: bad input returns 400 `{ "error": ..., "field": ... }`; anything else returns a short 500 message. Never send a stack trace to the user.
- Frontend: escape every value with `esc()` before putting it in `innerHTML`.

### 9. Style
- Java 17. Records and switch expressions are fine. 4-space indent.
- In new and changed code, prefer `private final` fields over public mutable fields.
- Comments are short, lowercase and plain English, like the existing code. Javadoc only for the class header and public methods that need it.
- Keep it simple. This is a course project that teammates must be able to read and explain in a demo.

### 10. Out of scope
- `submission/` only holds copies of the java files for upload, made by `submission/build.sh` from the `@author` lines. Do not hand-edit it; rebuild it when the user asks.
- Do not edit `docs/report/`, `docs/slides/` or `docs/proposal-group-10.pdf` unless asked.
- Update `README.md` when structure, commands or ownership change.

## Current layout (after Phase 6)

```
pom.xml, mvnw, mvnw.cmd, .mvn/   Maven parent (Spring Boot 3.3.5 parent for plugin versions), modules core, cli, api
run.sh, run.bat                  check | cli | web
data/                            saved crawl (prices.csv, pages/, raw/, price_history.csv)
core/   plain Java, all features, no dependencies. src/main/java/tokentally/
          model crawler parser provider(+openai gemini anthropic zai xai) index frequency spellcheck
          completion searchfrequency ranking validation(+PriceChecks) patterns cost storage util demo
          search(SearchService) catalog(Catalog, Comparison) app(Engine, Snapshot, SnapshotBuilder)
        src/test/java/tokentally/BuildCheck.java (runs in `verify` through exec-maven-plugin; surefire is skipped)
cli/    tokentally/cli/Menu.java (options with owner labels, loop, ask/pageUrl/printPrices helpers)
        tokentally/cli/commands/ one class per feature: Search, Completion, Frequency, SearchFrequency,
          Catalog, Compare, Cost, Patterns, Validation, Crawl, History, SpellCheck, Index, HtmlCleaner, Demo (+Command)
api/    Spring Boot, depends on the core jar. tokentally/api/
          ApiApplication, ApiErrors (@RestControllerAdvice for tokentally.api only)
          CostController (/recommend), SearchController (/search /complete /frequency /top-searches),
          CatalogController (/models /models/{id} /free /warnings), CompareController (/compare),
          HistoryController (/history/*),
          InsightsController (/stats /pages /patterns /problems /quality /crawl), DemoController (/error-demo /experiments)
          dto/ RecommendRequest, Stats, PageLink, TopSearch, ErrorMessage
        static/ index.html (markup + the component classes in <style type="text/tailwindcss">), tailwind.js,
          css/theme.css (colour tokens), js/tailwind-config.js (maps Tailwind colour names to the tokens),
          js/ api.js, ui.js, main.js (tabs), calculator, search, models, compare, history, insights, errors, experiments
```

`provider/Providers` is the one registry; it holds a parser constructor (not an instance) because `GeminiParser` keeps state while it parses. `app/Engine` is a slim entry point. All loaded data lives in one `Snapshot` record held in an `AtomicReference`; read it with `engine.snapshot()` once per request and use that one object. `recrawl()` is `synchronized` and swaps in a new snapshot only when it is complete. `Engine` has no public fields: use `snapshot()`, `store()`, `searches()`, `history()`. `load()` only reads (no crawl, no writes) and throws `IllegalStateException` with the absolute data path when data is missing. Only `CrawlAll.run` writes `price_history.csv`.

Calculator form text becomes a `Workload` only through `cost/WorkloadParser` (its `FieldProblem` carries the form field name; `ApiErrors` puts it in the 400 answer). The api (`parse`), the CLI (`CostCommand`, field by field so it stops at the first wrong answer) and `ErrorDemo` all use it, so there is one set of calculator messages. Do not write calculator messages anywhere else.

Controllers that build their own JSON use the `dto/` records; the others return core objects (`ModelPrice`, `Recommender.Pick`, `SearchService.SearchResult`, ...) so the JSON stays exactly as before.

`docs/report/report.md` (lines 266-267) still names `TokenTallyController`. Do not edit it unless the user asks.

## Target architecture

One feature = one package = one owner.

```
pom.xml, mvnw            parent build: modules core, cli, api
data/                    saved crawl (moved from core/data), shared by cli and api
core/  tokentally/
       model/            ModelPrice, Page
       crawler/          WebCrawler, Fetcher, RobotsTxtChecker, Crawler, CrawlAll
       parser/           HtmlCleaner, HtmlTable, PriceParser, Prices
       provider/         Provider (crawler + parser pair), Providers (the one registry)
         openai/ gemini/ anthropic/ zai/ xai/   <Name>Crawler, <Name>Parser
       index/            Tokenizer, InvertedIndex
       frequency/        FrequencyCounter, KMPMatcher, BoyerMoore, WholeWord
       spellcheck/       SpellChecker, EditDistance
       completion/       Trie, WordCompleter
       searchfrequency/  SearchFrequency
       ranking/          PageRanker
       validation/       InputValidator, PriceChecks
       patterns/         PatternExtractor
       cost/             Workload, WorkloadParser, CostCalculator, Recommender
       catalog/          Catalog (model list, model card, free models, warnings), Comparison (compare)
       search/           SearchService (combines index, spell check, ranking, search frequency)
       storage/          DataStore, PriceHistory
       util/             Heap
       demo/             ErrorDemo, Experiments (kept for the demo, isolated)
       app/              Engine (slim entry point), Snapshot, SnapshotBuilder
       (test) BuildCheck
cli/   tokentally/cli/   Menu + commands/ (one command class per feature)
api/   tokentally/api/   ApiApplication, ApiErrors, one controller per feature area, dto/
       static/           index.html + js/ (one module per tab) + tailwind.js
```

Design decisions:
- **Immutable snapshot:** all loaded data (prices, pages, index, trie, spell checker, ranker) lives in one `Snapshot` that never changes. A recrawl builds a new one and swaps it in with an `AtomicReference`, so a request never sees half-old, half-new data.
- **One provider registry:** `Providers` is the single list of crawler + parser pairs. No `switch` on provider names.
- **One build:** a Maven parent with modules; `api` and `cli` depend on the `core` jar instead of compiling its source.
- **Config:** one data folder setting, resolved to an absolute path at startup. If it is missing, stop with a clear message. Startup only reads: no crawl, no writes. Crawling and price history writes happen only when the user asks for a crawl.
- **One workload parser:** `WorkloadParser` (uses `InputValidator`) is the only place that turns form text into a `Workload`. CLI and api both use it.

## Refactor plan

| Phase | Work |
|---|---|
| 0 | Branch. Parent pom + Maven wrapper, modules core/cli/api, `data/` to the root. TestRunner still runs. |
| 1 | `git mv` into the feature packages, add `Provider`/`Providers`. Moves and imports only. |
| 2 | Split `Engine` into `Snapshot`, `SnapshotBuilder`, `SearchService`, `Catalog`, `PriceChecks`; slim `Engine`. Config and startup fixes. |
| 3 | api: per-feature controllers, request/response records, `ApiErrors`, `WorkloadParser`. Same URLs and JSON. |
| 4 | cli: `Menu` + per-feature commands. Same options and output. |
| 5 | Frontend: split `index.html` into per-tab JS modules. |
| 6 | Replace `TestRunner` with `BuildCheck`, add Javadoc `@author` headers, update README. (done) |

Feature-level fixes (for example the cost calculator ignoring the request size when the minimum context is blank, `cost/Recommender.java` line 36) come after the refactor, as separate tasks.
