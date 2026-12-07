# filter-scraper

Mikroserwis zbierający strukturę filtrów (kolejność filtrów i wartości, liczniki) ze stron kategorii sklepów.

## Uruchomienie
```
mvn spring-boot:run
# jednorazowo, pobranie przeglądarki dla Playwright:
mvn exec:java -e -D exec.mainClass=com.microsoft.playwright.CLI -D exec.args="install --with-deps chromium"
```

## API
```
POST /api/scrape                  {"url": "https://www.mediaexpert.pl/komputery-i-tablety/urzadzenia-sieciowe/kamery-ip"}
GET  /api/hosts
GET  /api/hosts/{host}/categories
GET  /api/categories/{id}/filters
```

## Dodawanie sklepu
Dopisz hosta w `scraper.hosts` (application.yml) z selektorami CSS (`expand` = przycisk "Pokaż więcej", opcjonalny).
Zapisz HTML kategorii, wytnij kilka grup do `src/test/resources/` i dodaj test w `FilterExtractorTest`.
Selektory mediaexpert.pl dopasowano do zapisanej strony Kamery IP (25 grup filtrów).

## Zakres MVP
Jedna instancja, odświeżanie na żądanie (`POST /api/scrape`), żądania obsługiwane po kolei. Bez schedulera i kolejki.
