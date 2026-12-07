package pl.brandly.filterscraper.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.brandly.filterscraper.api.Dto;
import pl.brandly.filterscraper.repo.CategoryRepository;
import pl.brandly.filterscraper.repo.HostRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class QueryService {

    private final HostRepository hosts;
    private final CategoryRepository categories;

    public QueryService(HostRepository hosts, CategoryRepository categories) {
        this.hosts = hosts; this.categories = categories;
    }

    public List<String> hosts() {
        return hosts.findAll().stream().map(h -> h.getName()).sorted().toList();
    }

    public List<Dto.CategorySummary> categories(String host) {
        return categories.findByHostNameOrderByUrl(host).stream()
                .map(c -> new Dto.CategorySummary(c.getId(), c.getUrl(), c.getScrapedAt())).toList();
    }

    public Dto.CategoryFilters filters(Long categoryId) {
        var c = categories.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Kategoria nie istnieje"));
        var filters = c.getFilters().stream().map(f -> new Dto.FilterDto(
                f.getName(), f.getPosition(),
                f.getValues().stream().map(v -> new Dto.ValueDto(v.getValue(), v.getPosition(), v.getRecordCount())).toList()
        )).toList();
        return new Dto.CategoryFilters(c.getHost().getName(), c.getUrl(), c.getScrapedAt(), filters);
    }
}
