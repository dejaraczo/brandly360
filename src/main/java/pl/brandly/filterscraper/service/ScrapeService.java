package pl.brandly.filterscraper.service;

import org.jsoup.Jsoup;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import pl.brandly.filterscraper.domain.*;
import pl.brandly.filterscraper.repo.CategoryRepository;
import pl.brandly.filterscraper.repo.HostRepository;
import pl.brandly.filterscraper.scrape.*;

import java.net.URI;
import java.time.Instant;
import java.util.List;

@Service
public class ScrapeService {

    private final PageFetcher fetcher;
    private final FilterExtractor extractor;
    private final ScraperProperties props;
    private final HostRepository hosts;
    private final CategoryRepository categories;
    private final TransactionTemplate tx;

    public ScrapeService(PageFetcher fetcher, FilterExtractor extractor, ScraperProperties props,
                         HostRepository hosts, CategoryRepository categories, TransactionTemplate tx) {
        this.fetcher = fetcher; this.extractor = extractor; this.props = props;
        this.hosts = hosts; this.categories = categories; this.tx = tx;
    }

    /** Pobiera stronę przeglądarką (poza transakcją - może trwać długo) i podmienia snapshot filtrów kategorii. */
    public Long scrape(String url) {
        var selectors = selectorsFor(url);
        String html = fetcher.fetch(url, selectors, props.pageTimeoutMs());
        return process(url, html, selectors);
    }

    /** Przyjmuje HTML zapisany ręcznie z przeglądarki (np. gdy sklep wymaga weryfikacji) i przetwarza go tak samo jak pobrany. */
    public Long importHtml(String url, String html) {
        return process(url, html, selectorsFor(url));
    }

    private ScraperProperties.HostSelectors selectorsFor(String url) {
        String host = URI.create(url).getHost();
        var selectors = props.hosts().get(host);
        if (selectors == null) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Brak konfiguracji selektorów dla hosta: " + host);
        }
        return selectors;
    }

    private Long process(String url, String html, ScraperProperties.HostSelectors selectors) {
        String host = URI.create(url).getHost();
        List<ParsedFilter> parsed = extractor.extract(Jsoup.parse(html, url), selectors);
        if (parsed.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Nie znaleziono filtrów - sprawdź selektory dla " + host);
        }
        return tx.execute(status -> save(host, url, parsed));
    }

    private Long save(String hostName, String url, List<ParsedFilter> parsed) {
        Host host = hosts.findByName(hostName).orElseGet(() -> hosts.save(new Host(hostName)));
        Category cat = categories.findByUrl(url).orElseGet(() -> {
            Category c = new Category(); c.setHost(host); c.setUrl(url); return c;
        });
        cat.getFilters().clear();                       // orphanRemoval usuwa poprzedni snapshot
        for (ParsedFilter pf : parsed) {
            Filter f = new Filter();
            f.setCategory(cat); f.setName(pf.name()); f.setPosition(pf.position());
            for (ParsedFilter.ParsedValue pv : pf.values()) {
                FilterValue v = new FilterValue();
                v.setFilter(f); v.setValue(pv.value()); v.setPosition(pv.position()); v.setRecordCount(pv.count());
                f.getValues().add(v);
            }
            cat.getFilters().add(f);
        }
        cat.setScrapedAt(Instant.now());
        return categories.save(cat).getId();
    }
}
