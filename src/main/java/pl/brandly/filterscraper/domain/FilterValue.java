package pl.brandly.filterscraper.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter @Setter @NoArgsConstructor
public class FilterValue {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Filter filter;
    @Column(name = "attribute_value", nullable = false)   // "value" jest słowem zastrzeżonym w H2 2.x
    private String value;
    private int position;
    private Integer recordCount;   // null, gdy sklep nie pokazuje licznika
}
