package com.solveon.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Live public internet research service using zero-cost open web endpoints
 * (DuckDuckGo Instant Answer, DuckDuckGo Web HTML, Wikipedia API, StackExchange API).
 */
@Service
public class InternetResearchService {

    private static final Logger log = LoggerFactory.getLogger(InternetResearchService.class);

    private static final Pattern DDG_RESULT_LINK = Pattern.compile(
            "<a[^>]*class=\"result__a\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>",
            Pattern.DOTALL
    );
    private static final Pattern DDG_RESULT_SNIPPET = Pattern.compile(
            "<a[^>]*class=\"result__snippet\"[^>]*>(.*?)</a>",
            Pattern.DOTALL
    );

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public InternetResearchService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public List<WebSource> searchInternet(String query, String domainSlug) {
        if (query == null || query.isBlank()) {
            return List.of();
        }

        Map<String, WebSource> results = new LinkedHashMap<>();
        String cleanQuery = query.trim();

        // 1. DuckDuckGo Instant Answer API
        fetchDuckDuckGoInstant(cleanQuery, results);

        // 2. Wikipedia Search & Extracts API (great across science, finance, business, engineering, general)
        fetchWikipedia(cleanQuery, results);

        // 3. StackOverflow API when topic is technical / code
        if ("tech".equalsIgnoreCase(domainSlug) || cleanQuery.toLowerCase().matches(".*(java|spring|react|sql|api|error|bug|code|python|js|ts|css).*")) {
            fetchStackOverflow(cleanQuery, results);
        }

        // 4. Broad DuckDuckGo HTML web search
        fetchDuckDuckGoHtml(cleanQuery, results);

        return results.values().stream().limit(6).toList();
    }

    private void fetchDuckDuckGoInstant(String query, Map<String, WebSource> out) {
        try {
            String url = "https://api.duckduckgo.com/?q=" + encode(query) + "&format=json&no_html=1&skip_disambig=1";
            String body = get(url);
            if (body == null) return;

            JsonNode root = objectMapper.readTree(body);
            String absText = root.path("AbstractText").asText("");
            String absUrl = root.path("AbstractURL").asText("");
            String heading = root.path("Heading").asText("DuckDuckGo Knowledge");
            if (!absText.isBlank() && !absUrl.isBlank()) {
                out.putIfAbsent(absUrl, new WebSource(heading, absUrl, absText, "DuckDuckGo"));
            }
            for (JsonNode topic : root.path("RelatedTopics")) {
                if (out.size() >= 4) break;
                String text = topic.path("Text").asText("");
                String firstUrl = topic.path("FirstURL").asText("");
                if (!text.isBlank() && !firstUrl.isBlank()) {
                    out.putIfAbsent(firstUrl, new WebSource(shorten(text, 65), firstUrl, text, "DuckDuckGo"));
                }
            }
        } catch (Exception ex) {
            log.debug("DuckDuckGo instant lookup skipped: {}", ex.getMessage());
        }
    }

    private void fetchWikipedia(String query, Map<String, WebSource> out) {
        try {
            String url = "https://en.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch="
                    + encode(query)
                    + "&gsrlimit=2&prop=extracts|info&exintro=true&explaintext=true&exsentences=3&inprop=url&format=json";
            String body = get(url);
            if (body == null) return;

            JsonNode pages = objectMapper.readTree(body).path("query").path("pages");
            if (!pages.isObject()) return;

            pages.fields().forEachRemaining(entry -> {
                JsonNode page = entry.getValue();
                String title = page.path("title").asText("");
                String extract = page.path("extract").asText("");
                String fullUrl = page.path("fullurl").asText("");
                if (!title.isBlank() && !extract.isBlank() && !fullUrl.isBlank()) {
                    out.putIfAbsent(fullUrl, new WebSource(title + " — Wikipedia", fullUrl, extract, "Wikipedia"));
                }
            });
        } catch (Exception ex) {
            log.debug("Wikipedia lookup skipped: {}", ex.getMessage());
        }
    }

    private void fetchStackOverflow(String query, Map<String, WebSource> out) {
        try {
            String url = "https://api.stackexchange.com/2.3/search/advanced?order=desc&sort=relevance&site=stackoverflow&pagesize=2&q="
                    + encode(query);
            String body = get(url);
            if (body == null) return;

            JsonNode items = objectMapper.readTree(body).path("items");
            for (JsonNode item : items) {
                String title = stripTags(item.path("title").asText(""));
                String link = item.path("link").asText("");
                boolean answered = item.path("is_answered").asBoolean(false);
                int score = item.path("score").asInt(0);
                if (!title.isBlank() && !link.isBlank()) {
                    String snippet = String.format("StackOverflow discussion (%s, score: %d) covering: %s",
                            answered ? "has accepted/community answers" : "active thread", score, title);
                    out.putIfAbsent(link, new WebSource(title, link, snippet, "StackOverflow"));
                }
            }
        } catch (Exception ex) {
            log.debug("StackOverflow lookup skipped: {}", ex.getMessage());
        }
    }

    private void fetchDuckDuckGoHtml(String query, Map<String, WebSource> out) {
        try {
            String url = "https://html.duckduckgo.com/html/?q=" + encode(query);
            String html = get(url);
            if (html == null) return;

            List<String[]> links = new ArrayList<>();
            Matcher lm = DDG_RESULT_LINK.matcher(html);
            while (lm.find() && links.size() < 4) {
                String rawHref = lm.group(1);
                String title = stripTags(lm.group(2));
                String resolved = resolveDdgRedirect(rawHref);
                if (resolved.startsWith("http") && !title.isBlank()) {
                    links.add(new String[]{title, resolved});
                }
            }

            List<String> snippets = new ArrayList<>();
            Matcher sm = DDG_RESULT_SNIPPET.matcher(html);
            while (sm.find() && snippets.size() < 4) {
                snippets.add(stripTags(sm.group(1)));
            }

            for (int i = 0; i < links.size(); i++) {
                String title = links.get(i)[0];
                String href = links.get(i)[1];
                String snippet = i < snippets.size() ? snippets.get(i) : title;
                out.putIfAbsent(href, new WebSource(title, href, snippet, "Web"));
            }
        } catch (Exception ex) {
            log.debug("DuckDuckGo HTML search skipped: {}", ex.getMessage());
        }
    }

    private String get(String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(3))
                .header("User-Agent", "Mozilla/5.0 (compatible; SolveonAI/1.0)")
                .GET()
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        return resp.statusCode() >= 200 && resp.statusCode() < 300 ? resp.body() : null;
    }

    private String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private String stripTags(String html) {
        return html.replaceAll("<[^>]+>", " ")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String resolveDdgRedirect(String href) {
        if (href.contains("uddg=")) {
            int idx = href.indexOf("uddg=") + 5;
            int end = href.indexOf('&', idx);
            String encoded = end > idx ? href.substring(idx, end) : href.substring(idx);
            try {
                return java.net.URLDecoder.decode(encoded, StandardCharsets.UTF_8);
            } catch (Exception ignored) {
            }
        }
        return href.startsWith("//") ? "https:" + href : href;
    }

    private String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }

    public record WebSource(String title, String url, String snippet, String provider) {}
}
