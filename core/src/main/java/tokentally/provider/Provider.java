package tokentally.provider;

import java.util.function.Supplier;

import tokentally.crawler.Crawler;
import tokentally.parser.PriceParser;

/**
 * One provider: where to crawl and how to read its prices.
 *
 * @author Aakriti Mainali
 * @author Abhinav Pandey
 * @author Khem Raj Adhikari
 * @author Nishan Giri
 * @author Shrijana Karki
 */
public record Provider(Crawler crawler, Supplier<PriceParser> newParser) {

    /** The provider id: openai, gemini, anthropic, zai or xai. */
    public String id() {
        return crawler.provider();
    }

    /** A new parser every time, the gemini parser keeps state while it reads a page. */
    public PriceParser parser() {
        return newParser.get();
    }
}
