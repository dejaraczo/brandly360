package pl.brandly.filterscraper.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.brandly.filterscraper.domain.Host;

import java.util.Optional;

public interface HostRepository extends JpaRepository<Host, Long> {
    Optional<Host> findByName(String name);
}
