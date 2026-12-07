package pl.brandly.filterscraper;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import pl.brandly.filterscraper.scrape.FilterExtractor;
import pl.brandly.filterscraper.scrape.ParsedFilter;
import pl.brandly.filterscraper.scrape.ScraperProperties;
import pl.brandly.filterscraper.scrape.ScraperProperties.HostSelectors;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test na prawdziwym markupie Media Expert (fragment zapisanej strony Kamery IP) i na PRODUKCYJNEJ konfiguracji
 * selektorów z application.yml - zmiana strony sklepu zepsuje ten test, a nie dopiero działający serwis.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = FilterExtractorTest.Config.class, initializers = ConfigDataApplicationContextInitializer.class)
class FilterExtractorTest {

    @EnableConfigurationProperties(ScraperProperties.class)
    static class Config {}

    private static final String URL = "https://www.mediaexpert.pl/komputery-i-tablety/urzadzenia-sieciowe/kamery-ip";

    @Autowired ScraperProperties props;
    private static Document doc;
    private final FilterExtractor extractor = new FilterExtractor();

    @BeforeAll
    static void load() throws IOException {
        try (var in = FilterExtractorTest.class.getResourceAsStream("/mediaexpert-kamery-ip-filters.html")) {
            doc = Jsoup.parse(in, "UTF-8", URL);
        }
    }

    private List<ParsedFilter> parse() {
        var selectors = props.hosts().get("www.mediaexpert.pl");
        assertNotNull(selectors, "Brak selektorów dla www.mediaexpert.pl - klucz w application.yml musi mieć postać \"[www.mediaexpert.pl]\"");
        return extractor.extract(doc, selectors);
    }

    @Test
    void keepsFilterOrderAndNames() {
        var filters = parse();
        assertEquals(List.of("CENA", "DOSTĘPNOŚĆ", "MARKA", "OCENA UŻYTKOWNIKÓW"),
                filters.stream().map(ParsedFilter::name).toList());
        assertEquals(List.of(1, 2, 3, 4), filters.stream().map(ParsedFilter::position).toList());
    }

    @Test
    void parsesBrandValuesWithPositionsAndCounts() {
        var marka = parse().get(2);
        assertEquals(List.of("TP-LINK", "XIAOMI", "IMOU", "EZVIZ", "SETTI+"),
                marka.values().stream().map(ParsedFilter.ParsedValue::value).toList());
        assertEquals(List.of(1, 2, 3, 4, 5), marka.values().stream().map(ParsedFilter.ParsedValue::position).toList());
        assertEquals(List.of(47, 24, 53, 45, 11), marka.values().stream().map(ParsedFilter.ParsedValue::count).toList());
    }

    @Test
    void singleValueFilter() {
        var dostepnosc = parse().get(1);
        assertEquals(1, dostepnosc.values().size());
        assertEquals("Dostępny natychmiast", dostepnosc.values().get(0).value());
        assertEquals(275, dostepnosc.values().get(0).count());
    }

    @Test
    void priceGroupHasNoValues() {
        assertTrue(parse().get(0).values().isEmpty());   // CENA to pola od/do, nie lista atrybutów
    }

    @Test
    void valuesWithoutCounterGetNullCount() {
        var ocena = parse().get(3);
        assertEquals(List.of("5", "od 4", "od 3"), ocena.values().stream().map(ParsedFilter.ParsedValue::value).toList());
        assertTrue(ocena.values().stream().allMatch(v -> v.count() == null));
    }

    @Test
    void filterNameSelectorDoesNotCollideWithValueNameClass() {
        // .filter-name oznacza WARTOŚĆ, nazwa filtra jest w .header .title .text
        assertTrue(parse().stream().noneMatch(f -> f.name().equals("TP-LINK")));
    }

    @Test
    void parsesCountWithThousandsSeparatorAndNbsp() {
        var html = "<div class='g'><span class='t'>F</span>"
                + "<div class='i'><span class='n'>A</span><span class='c'>(1\u00a0234)</span></div>"
                + "<div class='i'><span class='n'>B</span><span class='c'>(2 345)</span></div></div>";
        var sel = new HostSelectors(".g", ".t", ".i", ".n", ".c", null, null);

        var values = extractor.extract(Jsoup.parse(html), sel).get(0).values();

        assertEquals(1234, values.get(0).count());
        assertEquals(2345, values.get(1).count());
    }
}
