package pl.brandly.filterscraper.scrape;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

@ConfigurationProperties("scraper")
public record ScraperProperties(int pageTimeoutMs, Map<String, HostSelectors> hosts) {

    public ScraperProperties {
        hosts = hosts == null ? Map.of() : hosts;
    }

    /** Selektory CSS opisujące drzewo filtrów sklepu. {@code expand} (opcjonalny) - przyciski rozwijające ukryte wartości. */
    public record HostSelectors(String filterGroup, String filterName, String valueItem,
                                String valueName, String valueCount, String waitFor, String expand) {}
}
