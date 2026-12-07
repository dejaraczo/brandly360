package pl.brandly.filterscraper.api;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.brandly.filterscraper.service.QueryService;
import pl.brandly.filterscraper.service.ScrapeService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class FilterController {

    private final ScrapeService scrape;
    private final QueryService query;

    public FilterController(ScrapeService scrape, QueryService query) {
        this.scrape = scrape; this.query = query;
    }

    /** Zleca pobranie filtrów dla kategorii (synchronicznie w MVP). */
    @PostMapping("/scrape")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> scrape(@Valid @RequestBody Dto.ScrapeRequest req) {
        return Map.of("categoryId", scrape.scrape(req.url()));
    }

    /** Import HTML zapisanego z przeglądarki: curl --data-binary @strona.html -H "Content-Type: text/html" "…/api/import?url=…" */
    @PostMapping(value = "/import", consumes = {"text/html", "text/plain"})
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> importHtml(@RequestParam String url, @RequestBody String html) {
        return Map.of("categoryId", scrape.importHtml(url, html));
    }

    @GetMapping("/hosts")
    public List<String> hosts() { return query.hosts(); }

    @GetMapping("/hosts/{host}/categories")
    public List<Dto.CategorySummary> categories(@PathVariable String host) { return query.categories(host); }

    @GetMapping("/categories/{id}/filters")
    public Dto.CategoryFilters filters(@PathVariable Long id) { return query.filters(id); }
}
