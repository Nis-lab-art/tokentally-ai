package tokentally.crawler;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import tokentally.model.Page;
import tokentally.parser.HtmlCleaner;

/**
 * Web crawler: breadth-first crawl with a queue and a hash set of seen urls. Every provider's
 * crawler (in {@code provider/}) says where to start and which links to follow; this class does
 * the crawl for all five, politely: robots.txt first, at most 20 pages and depth 2, 400 ms
 * between pages.
 *
 * @author Aakriti Mainali
 * @author Abhinav Pandey
 * @author Khem Raj Adhikari
 * @author Nishan Giri
 * @author Shrijana Karki
 */
public class WebCrawler {

    private static final Pattern HREF = Pattern.compile("href=\"([^\"#]+)");
    private static final Pattern MD_LINK = Pattern.compile("\\]\\((/[^)\\s]+)\\)");
    private static final String[] SKIP = {".png", ".jpg", ".jpeg", ".gif", ".svg", ".pdf", ".zip", ".css", ".js", ".json", ".xml", ".ico", ".webp", ".mp4", ".md", ".txt"};

    private final Fetcher fetcher = new Fetcher();
    private final RobotsTxtChecker robots = new RobotsTxtChecker(fetcher);
    private final int maxPages;
    private final int maxDepth;
    private final long delayMs;
    private final Consumer<String> progress;
    private BooleanSupplier stop = () -> false;

    // first page html
    public String startHtml;
    public ArrayList<String> errors = new ArrayList<>();

    /**
     * A crawler that reports every page it fetches, so a crawl can be followed live.
     *
     * @param progress receives one short line per fetched or skipped page
     */
    public WebCrawler(int maxPages, int maxDepth, long delayMs, Consumer<String> progress) {
        this.maxPages = maxPages;
        this.maxDepth = maxDepth;
        this.delayMs = delayMs;
        this.progress = progress;
    }

    /** The crawl checks this before every page and ends early when it is true. */
    public void stopWhen(BooleanSupplier stop) {
        this.stop = stop;
    }

    /**
     * Crawls one provider breadth first. The start page goes in the queue; each step takes the
     * oldest url out, checks robots.txt, fetches it and saves its title and text, then adds the
     * links on it that the provider wants and that are not in the seen set yet. A parallel queue
     * holds each url's depth, so links are only followed up to the depth limit. The seen set makes
     * every url visited once, so a page is never fetched twice. O(pages + links).
     */
    public ArrayList<Page> crawl(Crawler site) {
        ArrayList<Page> pages = new ArrayList<>();
        ArrayDeque<String> queue = new ArrayDeque<>();
        ArrayDeque<Integer> depths = new ArrayDeque<>();
        HashSet<String> seen = new HashSet<>();
        startHtml = null;

        String first = normalize(site.startUrl());
        queue.add(first);
        depths.add(0);
        seen.add(first);

        while (!queue.isEmpty() && pages.size() < maxPages) {
            if (stop.getAsBoolean()) {
                errors.add("stopped by the user");
                break;
            }
            String url = queue.poll();
            int depth = depths.poll();

            if (!robots.allowed(url)) {
                skip(site, "robots.txt blocks " + url);
                continue;
            }

            String html;
            String finalUrl;
            try {
                String[] got = fetcher.get(url);
                html = got[0];
                finalUrl = normalize(got[1]);
            } catch (Exception e) {
                skip(site, e.getMessage());
                continue;
            }

            if (startHtml == null) {
                startHtml = html;
            }
            pages.add(new Page(site.provider(), finalUrl, HtmlCleaner.title(html), HtmlCleaner.text(html)));

            if (depth < maxDepth) {
                for (String link : links(html, finalUrl)) {
                    if (!seen.contains(link) && site.follow(link)) {
                        seen.add(link);
                        queue.add(link);
                        depths.add(depth + 1);
                    }
                }
            }
            progress.accept(site.provider() + "  page " + pages.size() + "/" + maxPages + "  depth " + depth
                    + "  queue " + queue.size() + "  " + finalUrl);
            pause();
        }
        return pages;
    }

    /** Every link on a page (html href and markdown links), made absolute, without files like .png. */
    public static ArrayList<String> links(String html, String base) {
        ArrayList<String> out = new ArrayList<>();
        URI baseUri = URI.create(base);
        for (Pattern p : new Pattern[] {HREF, MD_LINK}) {
            Matcher m = p.matcher(html);
            while (m.find()) {
                try {
                    String abs = baseUri.resolve(HtmlCleaner.decode(m.group(1)).trim()).toString();
                    if (abs.startsWith("http") && !skipType(abs)) {
                        out.add(normalize(abs));
                    }
                } catch (Exception e) {
                    // bad link
                }
            }
        }
        return out;
    }

    /**
     * One spelling for one page: no #part, no ?query, no slash at the end and a lowercase host, so
     * the seen set does not hold the same page twice.
     */
    public static String normalize(String url) {
        int cut = url.indexOf('#');
        if (cut >= 0) {
            url = url.substring(0, cut);
        }
        cut = url.indexOf('?');
        if (cut >= 0) {
            url = url.substring(0, cut);
        }
        while (url.endsWith("/") && url.indexOf('/', 8) < url.length() - 1) {
            url = url.substring(0, url.length() - 1);
        }
        int hostEnd = url.indexOf('/', 8);
        if (hostEnd < 0) {
            return url.toLowerCase();
        }
        return url.substring(0, hostEnd).toLowerCase() + url.substring(hostEnd);
    }

    private static boolean skipType(String url) {
        String lower = url.toLowerCase();
        for (String ext : SKIP) {
            if (lower.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }

    // a page that was not crawled: kept in the error list and shown live
    private void skip(Crawler site, String message) {
        errors.add(message);
        progress.accept(site.provider() + "  skipped  " + message);
    }

    private void pause() {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
