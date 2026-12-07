package pl.brandly.filterscraper.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.brandly.filterscraper.domain.Category;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findByUrl(String url);
    List<Category> findByHostNameOrderByUrl(String hostName);
}
