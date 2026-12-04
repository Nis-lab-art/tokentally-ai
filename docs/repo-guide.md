---
title: "TokenTally AI: repository guide"
subtitle: "Group 10, COMP 8547, where everything is and where each member's code is"
---

# 1 the repository

GitHub: https://github.com/Nis-lab-art/tokentally-ai (branch `main`). Everything below is relative to the repository folder.

| folder or file | what is in it |
|---|---|
| `core/` | the whole program in plain Java, only the JDK, every member's crawler, parser and features. No Spring Boot |
| `core/src/main/java/tokentally/` | the Java packages, one package per feature (see section 3) |
| `core/src/test/java/tokentally/BuildCheck.java` | the build check that runs every feature once on the saved data |
| `cli/` | the command line menu (`Menu`) and one command class per menu option, uses only `core` |
| `api/` | the Spring Boot web api and the web page, by Abhinav and Nishan, uses the same `core` |
| `api/src/main/resources/static/` | the web page: `index.html`, one JavaScript file per tab in `js/`, colours in `css/theme.css`, `tailwind.js` |
| `data/` | the saved crawl: `raw/` pricing pages, `pages/` clean text, `prices/<provider>.csv`, the combined `prices.csv`, `price_history.csv` |
| `docs/` | report (`report/`), slides (`slides/`), defense preparation (`defense-prep.pdf`), this guide, demo videos (`demo/`), the proposal |
| `submission/` | the upload: source as .java and .txt by member, `presentation_code/` (every file side by side), the zip, report, slides and PDFs. Made by `submission/build.sh` |
| `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/` | the Maven build with the three modules core, cli and api, the wrapper means Maven does not need to be installed |
| `run.sh`, `run.bat` | start the program on Mac/Linux and Windows |
| `README.md` | overview, how to run, screenshots |
| `CLAUDE.md` | the team's rules for the code (owners, algorithms, style) |

# 2 how to run it

Needs Java 17 or newer, nothing else (the Maven wrapper downloads Maven the first time).

| what | Mac / Linux | Windows |
|---|---|---|
| build everything and run the check | `./run.sh check` | `run.bat check` |
| command line menu | `./run.sh cli` | `run.bat cli` |
| menu with one member's options | `./run.sh cli nishan` (abhinav, shrijana, aakriti, khem) | `run.bat cli nishan` |
| web page on http://localhost:8080 | `./run.sh web` | `run.bat web` |
| crawl the sites again (about a minute, rewrites data/) | `./run.sh crawl` | `run.bat crawl` |

In Eclipse: File > Import > Maven > Existing Maven Projects, pick the repository folder (it imports core, cli and api). Run `tokentally.cli.Menu` for the menu or `tokentally.api.ApiApplication` for the web page.

# 3 packages in core

| package | what it is | owner |
|---|---|---|
| `provider/openai`, `gemini`, `anthropic`, `zai`, `xai` | each provider's crawler and parser | Abhinav, Shrijana, Nishan, Aakriti, Khem Raj |
| `provider` | `Provider` (crawler and parser pair), `Providers` (the list of five) | all five |
| `crawler` | `WebCrawler` (breadth first), `Fetcher`, `RobotsTxtChecker`, `Crawler`, `CrawlAll` | all five |
| `parser` | `HtmlCleaner` (Khem Raj), `HtmlTable`, `PriceParser`, `Prices` (all five) | |
| `index` | `InvertedIndex`, `Tokenizer` | Abhinav |
| `frequency` | `FrequencyCounter`, `KMPMatcher`, `BoyerMoore`, `WholeWord` | Abhinav |
| `spellcheck` | `SpellChecker`, `EditDistance` | Nishan |
| `cost` | `Workload`, `WorkloadParser`, `CostCalculator`, `Recommender` | Nishan |
| `ranking` | `PageRanker` | Shrijana |
| `validation` | `InputValidator`, `PriceChecks` (also the data quality table) | Shrijana |
| `completion` | `Trie`, `WordCompleter` | Aakriti |
| `patterns` | `PatternExtractor` | Aakriti |
| `searchfrequency` | `SearchFrequency` | Khem Raj |
| `storage` | `DataStore` (files, per provider csv and combine) Abhinav, `PriceHistory` Khem Raj | |
| `util` | `Heap` | Nishan |
| `search`, `app` | `SearchService`, `Engine`, `Snapshot`, `SnapshotBuilder` | Abhinav |
| `catalog` | `Catalog` Abhinav, `Comparison` Aakriti | |
| `model` | `ModelPrice` Nishan, `Page` Shrijana | |
| `demo` | `ErrorDemo` Shrijana, `Experiments` Aakriti | |

# 4 where each member's code is

Every file names its owner in a Javadoc `@author` line at the top. This list is made from those lines.

## Abhinav Pandey

OpenAI crawler and parser, inverted indexing, frequency count (KMP and Boyer-Moore), engine and data storage. Extra feature: the Models tab

| file | path |
|---|---|
| `FrequencyCommand.java` | `cli/src/main/java/tokentally/cli/commands/FrequencyCommand.java` |
| `IndexCommand.java` | `cli/src/main/java/tokentally/cli/commands/IndexCommand.java` |
| `Engine.java` | `core/src/main/java/tokentally/app/Engine.java` |
| `Snapshot.java` | `core/src/main/java/tokentally/app/Snapshot.java` |
| `SnapshotBuilder.java` | `core/src/main/java/tokentally/app/SnapshotBuilder.java` |
| `Catalog.java` | `core/src/main/java/tokentally/catalog/Catalog.java` |
| `CatalogCommand.java` | `cli/src/main/java/tokentally/cli/commands/CatalogCommand.java` |
| `CatalogController.java` | `api/src/main/java/tokentally/api/CatalogController.java` |
| `models.js` | `api/src/main/resources/static/js/models.js` |
| `BoyerMoore.java` | `core/src/main/java/tokentally/frequency/BoyerMoore.java` |
| `FrequencyCounter.java` | `core/src/main/java/tokentally/frequency/FrequencyCounter.java` |
| `KMPMatcher.java` | `core/src/main/java/tokentally/frequency/KMPMatcher.java` |
| `WholeWord.java` | `core/src/main/java/tokentally/frequency/WholeWord.java` |
| `InvertedIndex.java` | `core/src/main/java/tokentally/index/InvertedIndex.java` |
| `Tokenizer.java` | `core/src/main/java/tokentally/index/Tokenizer.java` |
| `OpenAICrawler.java` | `core/src/main/java/tokentally/provider/openai/OpenAICrawler.java` |
| `OpenAIParser.java` | `core/src/main/java/tokentally/provider/openai/OpenAIParser.java` |
| `SearchService.java` | `core/src/main/java/tokentally/search/SearchService.java` |
| `DataStore.java` | `core/src/main/java/tokentally/storage/DataStore.java` |

## Nishan Giri

Anthropic crawler and parser, spell checking, workload cost calculator, heap. Extra feature: the Cost calculator tab

| file | path |
|---|---|
| `CostCommand.java` | `cli/src/main/java/tokentally/cli/commands/CostCommand.java` |
| `SpellCheckCommand.java` | `cli/src/main/java/tokentally/cli/commands/SpellCheckCommand.java` |
| `CostCalculator.java` | `core/src/main/java/tokentally/cost/CostCalculator.java` |
| `Recommender.java` | `core/src/main/java/tokentally/cost/Recommender.java` |
| `Workload.java` | `core/src/main/java/tokentally/cost/Workload.java` |
| `WorkloadParser.java` | `core/src/main/java/tokentally/cost/WorkloadParser.java` |
| `CostController.java` | `api/src/main/java/tokentally/api/CostController.java` |
| `calculator.js` | `api/src/main/resources/static/js/calculator.js` |
| `ModelPrice.java` | `core/src/main/java/tokentally/model/ModelPrice.java` |
| `AnthropicCrawler.java` | `core/src/main/java/tokentally/provider/anthropic/AnthropicCrawler.java` |
| `AnthropicParser.java` | `core/src/main/java/tokentally/provider/anthropic/AnthropicParser.java` |
| `EditDistance.java` | `core/src/main/java/tokentally/spellcheck/EditDistance.java` |
| `SpellChecker.java` | `core/src/main/java/tokentally/spellcheck/SpellChecker.java` |
| `Heap.java` | `core/src/main/java/tokentally/util/Heap.java` |

## Shrijana Karki

Gemini crawler and parser, page ranking, data validation, error handling demo, build check. Extra feature: the About the data tab

| file | path |
|---|---|
| `ValidationCommand.java` | `cli/src/main/java/tokentally/cli/commands/ValidationCommand.java` |
| `ErrorDemo.java` | `core/src/main/java/tokentally/demo/ErrorDemo.java` |
| `Page.java` | `core/src/main/java/tokentally/model/Page.java` |
| `GeminiCrawler.java` | `core/src/main/java/tokentally/provider/gemini/GeminiCrawler.java` |
| `GeminiParser.java` | `core/src/main/java/tokentally/provider/gemini/GeminiParser.java` |
| `PageRanker.java` | `core/src/main/java/tokentally/ranking/PageRanker.java` |
| `InputValidator.java` | `core/src/main/java/tokentally/validation/InputValidator.java` |
| `PriceChecks.java` | `core/src/main/java/tokentally/validation/PriceChecks.java` |
| `InsightsController.java` | `api/src/main/java/tokentally/api/InsightsController.java` |
| `insights.js` | `api/src/main/resources/static/js/insights.js` |
| `BuildCheck.java` | `core/src/test/java/tokentally/BuildCheck.java` |

## Aakriti Mainali

Z.ai crawler and parser, word completion, finding patterns, command line menu, experiments. Extra feature: the Compare tab

| file | path |
|---|---|
| `Menu.java` | `cli/src/main/java/tokentally/cli/Menu.java` |
| `CompletionCommand.java` | `cli/src/main/java/tokentally/cli/commands/CompletionCommand.java` |
| `PatternsCommand.java` | `cli/src/main/java/tokentally/cli/commands/PatternsCommand.java` |
| `Trie.java` | `core/src/main/java/tokentally/completion/Trie.java` |
| `WordCompleter.java` | `core/src/main/java/tokentally/completion/WordCompleter.java` |
| `Experiments.java` | `core/src/main/java/tokentally/demo/Experiments.java` |
| `PatternExtractor.java` | `core/src/main/java/tokentally/patterns/PatternExtractor.java` |
| `ZaiCrawler.java` | `core/src/main/java/tokentally/provider/zai/ZaiCrawler.java` |
| `ZaiParser.java` | `core/src/main/java/tokentally/provider/zai/ZaiParser.java` |
| `Comparison.java` | `core/src/main/java/tokentally/catalog/Comparison.java` |
| `CompareCommand.java` | `cli/src/main/java/tokentally/cli/commands/CompareCommand.java` |
| `CompareController.java` | `api/src/main/java/tokentally/api/CompareController.java` |
| `compare.js` | `api/src/main/resources/static/js/compare.js` |

## Khem Raj Adhikari

xAI crawler and parser, search frequency, html cleaning. Extra feature: the Price history tab

| file | path |
|---|---|
| `HtmlCleanerCommand.java` | `cli/src/main/java/tokentally/cli/commands/HtmlCleanerCommand.java` |
| `SearchFrequencyCommand.java` | `cli/src/main/java/tokentally/cli/commands/SearchFrequencyCommand.java` |
| `HtmlCleaner.java` | `core/src/main/java/tokentally/parser/HtmlCleaner.java` |
| `XaiCrawler.java` | `core/src/main/java/tokentally/provider/xai/XaiCrawler.java` |
| `XaiParser.java` | `core/src/main/java/tokentally/provider/xai/XaiParser.java` |
| `SearchFrequency.java` | `core/src/main/java/tokentally/searchfrequency/SearchFrequency.java` |
| `HistoryCommand.java` | `cli/src/main/java/tokentally/cli/commands/HistoryCommand.java` |
| `PriceHistory.java` | `core/src/main/java/tokentally/storage/PriceHistory.java` |
| `HistoryController.java` | `api/src/main/java/tokentally/api/HistoryController.java` |
| `history.js` | `api/src/main/resources/static/js/history.js` |

## Abhinav Pandey and Nishan Giri

web api (Spring Boot) and web page shell, not a course requirement. Each tab's controller and script belong to the tab's owner (above)

| file | path |
|---|---|
| `ApiApplication.java` | `api/src/main/java/tokentally/api/ApiApplication.java` |
| `ApiErrors.java` | `api/src/main/java/tokentally/api/ApiErrors.java` |
| `DemoController.java` | `api/src/main/java/tokentally/api/DemoController.java` |
| `SearchController.java` | `api/src/main/java/tokentally/api/SearchController.java` |
| `ErrorMessage.java` | `api/src/main/java/tokentally/api/dto/ErrorMessage.java` |
| `PageLink.java` | `api/src/main/java/tokentally/api/dto/PageLink.java` |
| `RecommendRequest.java` | `api/src/main/java/tokentally/api/dto/RecommendRequest.java` |
| `Stats.java` | `api/src/main/java/tokentally/api/dto/Stats.java` |
| `TopSearch.java` | `api/src/main/java/tokentally/api/dto/TopSearch.java` |
| `theme.css` | `api/src/main/resources/static/css/theme.css` |
| `index.html` | `api/src/main/resources/static/index.html` |
| `api.js` | `api/src/main/resources/static/js/api.js` |
| `errors.js` | `api/src/main/resources/static/js/errors.js` |
| `experiments.js` | `api/src/main/resources/static/js/experiments.js` |
| `main.js` | `api/src/main/resources/static/js/main.js` |
| `search.js` | `api/src/main/resources/static/js/search.js` |
| `tailwind-config.js` | `api/src/main/resources/static/js/tailwind-config.js` |
| `ui.js` | `api/src/main/resources/static/js/ui.js` |

## All five members (shared)

shared crawler and parser tools, menu options that use everybody's work

| file | path |
|---|---|
| `CrawlCommand.java` | `cli/src/main/java/tokentally/cli/commands/CrawlCommand.java` |
| `DemoCommand.java` | `cli/src/main/java/tokentally/cli/commands/DemoCommand.java` |
| `SearchCommand.java` | `cli/src/main/java/tokentally/cli/commands/SearchCommand.java` |
| `CrawlAll.java` | `core/src/main/java/tokentally/crawler/CrawlAll.java` |
| `Crawler.java` | `core/src/main/java/tokentally/crawler/Crawler.java` |
| `Fetcher.java` | `core/src/main/java/tokentally/crawler/Fetcher.java` |
| `RobotsTxtChecker.java` | `core/src/main/java/tokentally/crawler/RobotsTxtChecker.java` |
| `WebCrawler.java` | `core/src/main/java/tokentally/crawler/WebCrawler.java` |
| `HtmlTable.java` | `core/src/main/java/tokentally/parser/HtmlTable.java` |
| `PriceParser.java` | `core/src/main/java/tokentally/parser/PriceParser.java` |
| `Prices.java` | `core/src/main/java/tokentally/parser/Prices.java` |
| `Provider.java` | `core/src/main/java/tokentally/provider/Provider.java` |
| `Providers.java` | `core/src/main/java/tokentally/provider/Providers.java` |

# 5 how a request goes through the code

**Command line:** `Menu` (cli) → the command class of the option → `Engine` (core) → the feature class, for example `SpellChecker` or `Recommender`.

**Web page:** a tab in `index.html` and its `js/` file → `/api/...` → a controller in `api/` → `Engine` (core) → the feature class. Errors go through `ApiErrors`.

**A crawl:** `CrawlAll` → for each entry in `Providers`: `WebCrawler` with the provider's crawler → the provider's parser → `DataStore` writes `data/prices/<provider>.csv` → `DataStore.combine()` writes `data/prices.csv` → `PriceHistory` records changes → `SnapshotBuilder` builds the new data in memory.

# 6 the upload files

| file in `submission/` | what |
|---|---|
| `source_java/<member>/` and `source_txt/<member>/` | every source file by owner, as .java and as .txt |
| `presentation_code/java` and `/txt` | every Java file side by side, not split by member or package |
| `FILES.md` | the same file list by member |

The report, the slides and the algorithm map are Google files, linked from the README.

Rebuild the source folders after a change: commit, then run `submission/build.sh`.
