package tokentally.provider;

import java.util.List;

import tokentally.provider.anthropic.AnthropicCrawler;
import tokentally.provider.anthropic.AnthropicParser;
import tokentally.provider.gemini.GeminiCrawler;
import tokentally.provider.gemini.GeminiParser;
import tokentally.provider.openai.OpenAICrawler;
import tokentally.provider.openai.OpenAIParser;
import tokentally.provider.xai.XaiCrawler;
import tokentally.provider.xai.XaiParser;
import tokentally.provider.zai.ZaiCrawler;
import tokentally.provider.zai.ZaiParser;

// owner: Aakriti Mainali, Abhinav Pandey, Khem Raj Adhikari, Nishan Giri, Shrijana Karki
// the one list of providers, in crawl order. add a provider here and nowhere else
public final class Providers {

    public static final List<Provider> ALL = List.of(
        new Provider(new OpenAICrawler(), OpenAIParser::new),
        new Provider(new GeminiCrawler(), GeminiParser::new),
        new Provider(new AnthropicCrawler(), AnthropicParser::new),
        new Provider(new ZaiCrawler(), ZaiParser::new),
        new Provider(new XaiCrawler(), XaiParser::new)
    );

    private Providers() {
    }

    public static Provider byId(String id) {
        for (Provider provider : ALL) {
            if (provider.id().equals(id)) {
                return provider;
            }
        }
        throw new IllegalArgumentException("no parser for " + id);
    }
}
