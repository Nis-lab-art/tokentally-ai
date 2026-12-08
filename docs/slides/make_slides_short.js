// short deck in the google slides theme, one slide per feature: node docs/slides/make_slides_short.js (needs pptxgenjs)
const path = require('path')
const fs = require('fs')
const pptxgen = require('pptxgenjs')
const p = new pptxgen()
p.layout = 'LAYOUT_WIDE'
const INK = '212121', MUTED = '5F5F5F', ACC = 'B7410E', SOFT = 'FBEDE6', GREY = 'D3D3D3', WHITE = 'FFFFFF', F = 'Arial'
const FIG = path.join(__dirname, '../report/figures')
p.defineSlideMaster({ title: 'PLAIN', background: { color: WHITE }, slideNumber: { x: 12.4, y: 7.0, color: MUTED, fontSize: 10, fontFace: F } })

function text(s, t, x, y, w, h, o = {}) { s.addText(t, { x, y, w, h, fontSize: 16, color: INK, fontFace: F, valign: 'top', margin: 0, ...o }) }
function picture(s, file, x, y, w, h) {
  const b = fs.readFileSync(path.join(FIG, file))
  const iw = b.readUInt32BE(16), ih = b.readUInt32BE(20), k = Math.min(w / iw, h / ih)
  s.addImage({ path: path.join(FIG, file), x: x + (w - iw * k) / 2, y, w: iw * k, h: ih * k, line: { color: 'DDDDDD', width: 0.75 } })
}
function code(s, src, x, y, w, h) {
  s.addShape(p.ShapeType.rect, { x, y, w, h, fill: { color: 'F4F4F4' }, line: { color: 'DDDDDD', width: 0.75 } })
  text(s, src, x + 0.2, y + 0.15, w - 0.4, h - 0.3, { fontFace: 'Courier New', fontSize: 13, color: INK })
}
// two column table, first column peach and bold like the google deck
function rows(s, data, x, y, w, colW, size, rowH, boldLast) {
  s.addTable(data.map((r) => r.map((c, i) => ({ text: c, options: { fill: { color: i === 0 ? SOFT : WHITE }, bold: i === 0 || (boldLast && i === r.length - 1) } }))),
    { x, y, w, colW, fontSize: size, fontFace: F, color: INK, rowH, valign: 'middle', border: { type: 'solid', color: 'DDDDDD', pt: 0.75 } })
}
function plain(title, notes) {
  const s = p.addSlide({ masterName: 'PLAIN' })
  text(s, title, 0.6, 0.35, 12, 0.8, { fontSize: 30, bold: true })
  s.addNotes(notes)
  return s
}
const FILES = {
  'Web crawler': 'WebCrawler, Crawler, Fetcher, RobotsTxtChecker, CrawlAll',
  'HTML parser': 'HtmlCleaner, HtmlTable, PriceParser, Prices',
  'Inverted index': 'InvertedIndex, Tokenizer',
  'Frequency count': 'FrequencyCounter, BoyerMoore, KMPMatcher, WholeWord',
  'Page ranking': 'PageRanker',
  'Spell checking': 'SpellChecker, EditDistance',
  'Word completion': 'Trie, WordCompleter',
  'Search frequency': 'SearchFrequency',
  'Data validation': 'InputValidator, PriceChecks',
  'Finding patterns': 'PatternExtractor',
  'Cost calculator (main feature)': 'Workload, WorkloadParser, CostCalculator, Recommender, Heap'
}
function feature(name, owner, what, how, src, shot, notes) {
  const s = plain(name, notes)
  text(s, owner, 0.6, 1.1, 6, 0.35, { fontSize: 15, bold: true, color: ACC })
  text(s, what, 0.6, 1.6, 5.4, 1.0, { fontSize: 18 })
  text(s, how, 0.6, 2.6, 5.4, 0.8, { fontSize: 15, color: MUTED })
  code(s, src, 0.6, 3.45, 5.5, 2.75)
  text(s, 'Java files: ' + FILES[name], 0.6, 6.4, 5.6, 0.5, { fontSize: 11, color: MUTED })
  if (shot) picture(s, shot, 6.5, 1.3, 6.3, 5.4)
  return s
}

// 1 title
let s = p.addSlide({ masterName: 'PLAIN' })
text(s, 'COMP 8547 Advanced Computing Concepts, Fall 2026', 0.9, 1.6, 11.5, 0.4, { fontSize: 14, color: MUTED })
text(s, 'TokenTally AI', 0.9, 2.1, 11.5, 1.0, { fontSize: 48, bold: true })
text(s, 'AI Model Pricing Comparison Engine', 0.9, 3.2, 11.5, 0.6, { fontSize: 24 })
text(s, 'We crawl the pricing pages of five AI providers, put every model price in one format, and work out what a workload costs per month.', 0.9, 4.0, 10.5, 0.9, { fontSize: 16, color: MUTED })
text(s, 'Group 10  ·  Variant: TokenTally AI, AI Model Pricing Comparison Engine', 0.9, 5.1, 11.5, 0.4, { fontSize: 16, bold: true, color: ACC })
text(s, 'Aakriti Mainali, Abhinav Pandey, Khem Raj Adhikari, Nishan Giri, Shrijana Karki', 0.9, 5.6, 11.5, 0.4, { fontSize: 13 })
s.addNotes('Presenter: Nishan · about 20 seconds\n- Hello, we are Group 10 and this is TokenTally AI.\n- AI model prices are spread over five pricing pages that all look different.\n- TokenTally reads them, puts every price in one format and tells you the cheapest model for your monthly workload.\n- Today: what it does, our features, who built what, then a live demo.')

// 2 workflow
s = plain('Workflow', 'Presenter: Abhinav · about 30 seconds\n- Walk the row left to right: crawl, clean, parse, save, use.\n- The crawler visits each provider\'s pricing pages and respects robots.txt.\n- Every algorithm is our own code; the core uses only the JDK.\n- The saved crawl: 5 providers, 64 pages, 187 prices, 4,642 words in the index.')
;[['Crawl', 'BFS with a queue and a hash set, robots.txt checked'], ['Clean HTML', 'Scripts, styles and tags removed'], ['Parse prices', 'Tag scanning and regex, no HTML library'], ['Save data', 'Prices as CSV, page text as files in data/'], ['Use it', 'Cost calculator, search, models, compare, history']].forEach(([a, b], i) => {
  const x = 0.6 + i * 2.45
  s.addShape(p.ShapeType.rect, { x, y: 1.6, w: 2.0, h: 0.6, fill: { color: GREY }, line: { color: 'AAAAAA', width: 0.75 } })
  text(s, a, x, 1.6, 2.0, 0.6, { fontSize: 15, bold: true, align: 'center', valign: 'middle' })
  text(s, b, x, 2.4, 2.0, 1.1, { fontSize: 13 })
  if (i < 4) text(s, '→', x + 2.0, 1.6, 0.45, 0.6, { fontSize: 18, color: MUTED, align: 'center', valign: 'middle' })
})
text(s, 'What the saved crawl holds', 0.6, 4.2, 8, 0.4, { fontSize: 14, bold: true })
;[['5', 'AI providers'], ['64', 'pages crawled'], ['187', 'model prices'], ['4,642', 'words in the index']].forEach(([n, l], i) => {
  const x = 0.6 + i * 3.1
  text(s, n, x, 4.7, 2.8, 0.9, { fontSize: 44, bold: true, color: ACC })
  text(s, l, x, 5.7, 2.8, 0.4, { fontSize: 14, color: MUTED })
})

// 3 features 1 of 2
s = plain('Features (1 of 2)', 'Presenter: Shrijana · about 30 seconds\n- These are the ten features from our proposal.\n- Read the list, one line each, no detail.\n- Each one is a standard algorithm we wrote ourselves: BFS, KMP and Boyer-Moore, edit distance, trie, heap, hash maps and regex.\n- You will see all of them working inside the app in the demo.')
rows(s, [['Web crawler', "Visits each provider's pricing pages and follows robots.txt"], ['HTML parser', 'Reads the price tables without any HTML library'], ['Inverted indexing', 'Finds every page that contains a word'], ['Frequency count', 'Counts a word on a page with KMP and Boyer-Moore'], ['Page ranking', 'Puts the most relevant pricing pages first'], ['Spell checking', 'Suggests the right word when you make a typo'], ['Word completion', 'Suggests words while you type'], ['Search frequency', 'Remembers searches and shows the popular ones'], ['Data validation', 'Rejects bad input with a clear message'], ['Finding patterns', 'Pulls prices, context windows and dates out of pages']], 0.6, 1.4, 12.1, [2.8, 9.3], 14, 0.5)

// 4 features 2 of 2
s = plain('Features (2 of 2)', 'Presenter: Aakriti · about 30 seconds\n- This is what a user actually uses.\n- The cost calculator is our main feature.\n- The course features live inside these: spell check and completion in Search and Compare, the frequency count on the model card, validation on every form.\n- Each member owns one of these app features (next slide).')
rows(s, [['Cost calculator', 'Enter your monthly workload, get the cheapest models (main feature)'], ['Search', 'One box: index, spell check, completion, ranking and popular searches'], ['Models', 'Every price, a card per model, free models and price warnings'], ['Compare', 'Up to 10 models side by side, the cheapest one named'], ['Price history', 'What changed in prices since the last crawl'], ['About the data', 'Data quality per provider and the pages we read']], 0.6, 1.4, 12.1, [2.8, 9.3], 16, 0.7)

// 5 contributions
s = plain('Contributions', 'Presenter: Khem Raj introduces, then each member says their own row · about 12 seconds each, 1 minute in total\n- Khem Raj: "Each of us crawled one provider, built two course features and one app feature."\n- Then in order: Abhinav, Khem Raj, Shrijana, Aakriti, Nishan, one sentence each on your row.\n- Keep it short; the demo shows the rest.')
text(s, 'Each member crawled one provider, built two core features and additional app feature', 0.6, 1.0, 12, 0.4, { fontSize: 14, bold: true, color: ACC })
rows(s, [['Abhinav Pandey', 'OpenAI crawler · Inverted indexing · Frequency count · Models', 'OpenAICrawler, OpenAIParser, InvertedIndex, FrequencyCounter, BoyerMoore, KMPMatcher'], ['Khem Raj Adhikari', 'xAI crawler · HTML cleaning · Search frequency · Price history', 'XaiCrawler, XaiParser, HtmlCleaner, SearchFrequency'], ['Shrijana Karki', 'Gemini crawler · Page ranking · Data validation · About the data', 'GeminiCrawler, GeminiParser, PageRanker, InputValidator'], ['Aakriti Mainali', 'Z.ai crawler · Word completion · Finding patterns · Compare', 'ZaiCrawler, ZaiParser, Trie, WordCompleter, PatternExtractor'], ['Nishan Giri', 'Anthropic crawler · Spell checking · Cost calculator · Shared heap', 'AnthropicCrawler, AnthropicParser, SpellChecker, EditDistance, CostCalculator, Recommender, Heap']], 0.6, 1.6, 12.1, [2.2, 4.6, 5.3], 12, 0.9)

// features
feature('Web crawler', 'Shared · each member wrote one provider', 'Visits each provider\'s pricing pages, one by one, and follows robots.txt.', 'Breadth first: a queue for the next page, a hash set so no page is read twice.',
  'queue.add(startUrl)\nseen.add(startUrl)\nwhile (!queue.isEmpty()) {\n  url = queue.poll()\n  if (!robots.allowed(url)) continue\n  html = fetch(url)\n  for (link : linksIn(html))\n    if (seen.add(link))\n      queue.add(link)\n}', 'web-models.png',
  '0:20. one crawler for all five sites. depth 2, at most 20 pages per provider.')
feature('HTML parser', 'Khem Raj · HTML cleaning', 'Removes scripts, styles and tags so only the text and the price tables are left.', 'No HTML library. One pass over the page, own code.',
  'for (tag : DROP)\n  html = removeBlocks(html, tag)\n\nhtml = html.replaceAll("<[^>]*>", " ")\n\ntext = decode(html)  // &amp; -> &\nreturn tidy(text)', 'web-patterns.png',
  '0:20. everything after this, index, search, prices, uses the clean text.')
feature('Inverted index', 'Abhinav · OpenAI', 'Finds every page that contains a word, without reading every page.', 'A hash map: word to pages to positions. Lookup is O(1) on average.',
  'Map<String, Map<Page, List<Integer>>>\n  index = new HashMap<>()\n\nadd(word, page, position):\n  index.get(word)\n       .get(page).add(position)\n\nfind(word) -> index.get(word)', 'web-search.png',
  '0:20. the map is built once from all pages. thousands of times faster than reading every page.')
feature('Frequency count', 'Abhinav · OpenAI', 'Counts how many times a word appears on a page.', 'KMP and Boyer-Moore, both our own. Boyer-Moore checks about 4.6 times fewer characters.',
  'count = 0; i = 0\nwhile (i <= text.length - word.length) {\n  if (text.startsWith(word, i)) {\n    count++\n    i += word.length\n  } else {\n    i += skip(text[i])  // bad character\n  }\n}', 'web-frequency.png',
  '0:20. press count on a page and both algorithms give the same number.')
feature('Page ranking', 'Shrijana · Gemini', 'Puts the most relevant pricing pages first.', 'Score is the keyword count. A max heap returns the best page first, O(n log n).',
  'heap = new MaxHeap(byScore)\nfor (page : pages)\n  heap.add(page, count(keyword, page))\n\nwhile (!heap.isEmpty())\n  result.add(heap.poll())', 'wi-search-typo.png',
  '0:20. ties go to the page with more of the keywords.')
feature('Spell checking', 'Nishan · Anthropic', 'Suggests the right word when you make a typo, "gemnii" becomes "gemini".', 'Edit distance with a dp table, O(a x b). A heap keeps the closest words.',
  'for (i = 1..a) for (j = 1..b)\n  d[i][j] = min(\n    d[i-1][j] + 1,      // delete\n    d[i][j-1] + 1,      // insert\n    d[i-1][j-1] + cost) // replace\n\nbest words = smallest d[a][b]', 'wi-search-typo.png',
  '0:20. type gemnii in the search box and show did you mean.')
feature('Word completion', 'Aakriti · Z.ai', 'Suggests words while you type.', 'A trie with a count on each word. A heap returns the most used words.',
  'insert(word):\n  node = root\n  for (ch : word)\n    node = node.child(ch)\n  node.count++\n\ncomplete(prefix):\n  node = walk(prefix)\n  return top3(node.words)', 'web-completion.png',
  '0:20. type claude-op. about 30 times faster than scanning every word.')
feature('Search frequency', 'Khem Raj · xAI', 'Remembers every search and shows the popular ones.', 'A hash map saved to a file. A tree map sorts the top searches.',
  'counts.merge(query, 1, Integer::sum)\nsaveToFile(counts)\n\ntop = new TreeMap<>(byCountDesc)\ntop.putAll(counts)', 'web-insights.png',
  '0:20. insights tab. broken lines in the file are skipped, 20 threads count correctly.')
feature('Data validation', 'Shrijana · Gemini', 'Rejects bad input with a clear message.', 'Regular expressions for tokens, money, percent, date and search text.',
  'TOKENS = "[0-9]+(\\\\.[0-9]+)?\\\\s*[kKmM]?"\n\nif (!input.matches(TOKENS))\n  return error("use a number like 2M or 500K")\nif (input.contains("<script"))\n  return error("not allowed")', 'wi-calculator-reject.png',
  '0:20. 54 bad and extreme inputs, all handled with a message, none crash.')
feature('Finding patterns', 'Aakriti · Z.ai', 'Pulls prices, context sizes, dates and model ids out of the page text.', 'Regular expressions, one for each kind.',
  'PRICE = "\\\\$[0-9]+(\\\\.[0-9]+)?"\nCONTEXT = "[0-9]+[kKmM] context"\n\nm = Pattern.compile(PRICE).matcher(text)\nwhile (m.find())\n  found.add(m.group())', 'web-patterns.png',
  '0:20. the same text, three kinds of facts.')
feature('Cost calculator (main feature)', 'Nishan · Anthropic', 'Type a monthly workload, get the cheapest models first.', 'Counts cached input, batch discount and long context. A min heap picks the cheapest.',
  'input  = tokens/day * 30 * price_in\noutput = tokens/day * 30 * price_out\ncost   = input + output\n\nif (batch) cost = cost * 0.5\n\nheap.add(model, cost)\nreturn heap.pollAll()  // cheapest first', 'web-calculator.png',
  '0:20. 2M input and 500K output a day. say the best pick and the cost.')

// demo
s = plain('Live demo', 'Driver: Nishan at the laptop, each person talks over their own step · about 3 minutes\n- Before the talk: run ./run.sh web and open localhost:8080. It runs on the saved crawl, so no internet is needed.\n- 1 Nishan: Cost calculator with 2M input and 500K output a day; show the best pick and the ranked list.\n- 2 Shrijana: search "gemnii pricing"; show "did you mean gemini", the suggestions while typing and the ranked pages.\n- 3 Abhinav: Models; open a model card, show the price notes and the pages that mention it.\n- 4 Aakriti: Compare three models, the cheapest is named; mistype one to show the suggestion.\n- 5 Khem Raj: Price history, then About the data.\n- If the web app fails: ./run.sh cli shows the same features.')
rows(s, [['1', 'Cost calculator: enter 2M input and 500K output tokens a day, see the cheapest models', 'Nishan'], ['2', 'Search "gemnii pricing": "did you mean gemini", suggestions while typing, ranked pages', 'Shrijana'], ['3', 'Models: open a model card, see its price notes and the pages that mention it', 'Abhinav'], ['4', 'Compare: pick three models, the cheapest is named; mistype one to get a suggestion', 'Aakriti'], ['5', 'Price history: what changed since the last crawl; then About the data', 'Khem Raj']], 0.6, 1.4, 12.1, [0.7, 9.4, 2.0], 15, 0.8, true)

// references
s = plain('References', 'Presenter: Khem Raj · about 15 seconds, then questions\n- The prices come from the five official pricing pages, read on 2 December 2026.\n- Thank the audience and invite questions; each of us can explain our own files.')
text(s, ['OpenAI API pricing, developers.openai.com/api/docs/pricing', 'Google Gemini API pricing, ai.google.dev/gemini-api/docs/pricing', 'Anthropic Claude pricing, platform.claude.com/docs/en/about-claude/pricing', 'Z.ai pricing, docs.z.ai/guides/overview/pricing', 'xAI pricing, docs.x.ai/developers/pricing', 'Course lecture notes on tries, heaps, edit distance, KMP and Boyer-Moore', 'Spring Boot documentation, spring.io/projects/spring-boot', 'Tailwind CSS, tailwindcss.com', 'Our code, github.com/Nis-lab-art/tokentally-ai'].map((t, i, a) => ({ text: t, options: { bullet: true, breakLine: i < a.length - 1 } })), 0.6, 1.5, 12, 5, { fontSize: 18, paraSpaceAfter: 8 })

p.writeFile({ fileName: path.join(__dirname, '../../submission/TokenTally_AI_Presentation.pptx') }).then((f) => console.log(f))
