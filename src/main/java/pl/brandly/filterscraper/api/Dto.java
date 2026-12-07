package pl.brandly.filterscraper.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.time.Instant;
import java.util.List;

public final class Dto {
    private Dto() {}

    public record ScrapeRequest(@NotBlank @Pattern(regexp = "^https?://.+") String url) {}
    public record CategorySummary(Long id, String url, Instant scrapedAt) {}
    public record ValueDto(String value, int position, Integer count) {}
    public record FilterDto(String name, int position, List<ValueDto> values) {}
    public record CategoryFilters(String host, String url, Instant scrapedAt, List<FilterDto> filters) {}
}
