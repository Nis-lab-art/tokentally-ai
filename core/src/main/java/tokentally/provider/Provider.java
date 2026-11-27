package tokentally.provider;

import java.util.function.Supplier;

import tokentally.crawler.Crawler;
import tokentally.parser.PriceParser;

// owner: Aakriti Mainali, Abhinav Pandey, Khem Raj Adhikari, Nishan Giri, Shrijana Karki
// one provider: where to crawl and how to read its prices
public record Provider(Crawler crawler, Supplier<PriceParser> newParser) {

    // openai, gemini, anthropic, zai or xai
    public String id() {
        return crawler.provider();
    }

    // a new parser every time, the gemini parser keeps state while it reads a page
    public PriceParser parser() {
        return newParser.get();
    }
}
