package pl.brandly.filterscraper.scrape;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Parsuje HTML na filtry według selektorów skonfigurowanych dla hosta. Czysty parsing - łatwy do testów na zapisanym HTML. */
@Component
public class FilterExtractor {

    public List<ParsedFilter> extract(Document doc, ScraperProperties.HostSelectors s) {
        List<ParsedFilter> result = new ArrayList<>();
        int fPos = 0;
        for (Element group : doc.select(s.filterGroup())) {
            Element nameEl = group.selectFirst(s.filterName());
            if (nameEl == null || nameEl.text().isBlank()) continue;

            List<ParsedFilter.ParsedValue> values = new ArrayList<>();
            int vPos = 0;
            for (Element item : group.select(s.valueItem())) {
                Element valEl = item.selectFirst(s.valueName());
                if (valEl == null || valEl.text().isBlank()) continue;
                Element cntEl = item.selectFirst(s.valueCount());
                values.add(new ParsedFilter.ParsedValue(valEl.text().trim(), ++vPos, parseCount(cntEl)));
            }
            result.add(new ParsedFilter(nameEl.text().trim(), ++fPos, values));
        }
        return result;
    }

    /** "(1 234)" -> 1234; brak licznika -> null. Usuwa wszystko poza cyframi (także spacje niełamliwe). */
    static Integer parseCount(Element el) {
        if (el == null) return null;
        String digits = el.text().replaceAll("\\D", "");
        return digits.isEmpty() ? null : Integer.valueOf(digits);
    }
}
