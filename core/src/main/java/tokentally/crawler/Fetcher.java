package tokentally.crawler;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

/**
 * Downloads pages.
 *
 * @author Aakriti Mainali
 * @author Abhinav Pandey
 * @author Khem Raj Adhikari
 * @author Nishan Giri
 * @author Shrijana Karki
 */
public class Fetcher {

    public static final String USER_AGENT = "Mozilla/5.0 (compatible; TokenTallyBot/1.0; COMP8547 course project)";

    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    /**
     * Downloads a page with the TokenTallyBot user agent. A timeout, a 429 or a 5xx is tried once
     * more after 1.5 seconds.
     *
     * @return the html and the final url after redirects
     */
    public String[] get(String url) throws Exception {
        try {
            return once(url);
        } catch (RetryableException e) {
            Thread.sleep(1500);
            try {
                return once(url);
            } catch (RetryableException again) {
                throw new Exception(again.getMessage() + " (tried twice)");
            }
        }
    }

    private static class RetryableException extends Exception {
        RetryableException(String message) {
            super(message);
        }
    }

    private String[] once(String url) throws Exception {
        HttpRequest request;
        try {
            request = HttpRequest.newBuilder(URI.create(url))
                    .header("User-Agent", USER_AGENT)
                    .header("Accept-Language", "en")
                    .timeout(Duration.ofSeconds(30))
                    .GET()
                    .build();
        } catch (IllegalArgumentException e) {
            throw new Exception("bad url " + url);
        }
        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (HttpTimeoutException e) {
            throw new RetryableException("timeout for " + url);
        } catch (IOException e) {
            throw new RetryableException("no connection for " + url);
        }
        int code = response.statusCode();
        if (code == 429 || code >= 500) {
            throw new RetryableException("http " + code + " for " + url);
        }
        if (code != 200) {
            throw new Exception("http " + code + " for " + url);
        }
        String type = response.headers().firstValue("content-type").orElse("");
        if (!type.isEmpty() && !type.contains("html") && !type.contains("text")) {
            throw new Exception("not a html page " + url);
        }
        return new String[] {response.body(), response.uri().toString()};
    }

    /** The html of a page, or null when it can not be fetched (used for robots.txt). */
    public String getQuietly(String url) {
        try {
            return get(url)[0];
        } catch (Exception e) {
            return null;
        }
    }
}
