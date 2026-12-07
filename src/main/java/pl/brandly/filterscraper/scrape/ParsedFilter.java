package pl.brandly.filterscraper.scrape;

import java.util.List;

public record ParsedFilter(String name, int position, List<ParsedValue> values) {
    public record ParsedValue(String value, int position, Integer count) {}
}
