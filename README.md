# filter-scraper

Mikroserwis zbierający strukturę filtrów ze stron kategorii sklepów internetowych
(np. https://www.mediaexpert.pl/komputery-i-tablety/urzadzenia-sieciowe/kamery-ip) i udostępniający ją przez REST API.

Dla każdej kategorii zapisywane są: host, link do kategorii, nazwa i pozycja filtra oraz nazwa, pozycja
i liczba rekordów (liczba w nawiasie) każdej wartości filtra, np. producenta.

**Stos:** Java 21, Maven, Spring Boot 3.3, Spring Data JPA, Playwright (renderowanie JS), Jsoup (parsowanie), H2 (dev) / PostgreSQL (docelowo).

**Zakres MVP:** jedna instancja, odświeżanie na żądanie, żądania obsługiwane po kolei. Bez schedulera, kolejki i historii zmian
(ponowne pobranie kategorii podmienia poprzedni stan).

## Uruchomienie

```bash
# 1. jednorazowo: przeglądarka dla Playwright
mvn compile exec:java -D exec.mainClass=com.microsoft.playwright.CLI -D exec.args="install chromium"

# 2. testy i start (port 8080, baza H2 w ./data/filters)
mvn test
mvn spring-boot:run
```

Uwaga: Playwright Java przy pierwszym użyciu może dodatkowo pobrać Firefoksa i WebKit (około 150 MB, jednorazowo).

## Przykładowe wywołania (curl)

**Import zapisanego HTML** (sposób zalecany dla sklepów z weryfikacją antybotową, patrz niżej):
```bash
curl -X POST "http://localhost:8080/api/import?url=https://www.mediaexpert.pl/komputery-i-tablety/urzadzenia-sieciowe/kamery-ip" \
  -H "Content-Type: text/html" \
  --data-binary @"samples/Kamery IP - niskie ceny i setki opinii w Media Expert.html"
# → 201 {"categoryId":1}
```
To samo skryptem (pobiera też wynik): `scripts/import-html.sh [plik.html] [url-kategorii]`.
Używaj `--data-binary`, nie `-d` (`-d` usuwa znaki nowej linii i może uszkodzić HTML).

**Automatyczne pobranie strony przeglądarką** (tylko dla sklepów bez weryfikacji antybotowej):
```bash
curl -X POST http://localhost:8080/api/scrape \
  -H "Content-Type: application/json" \
  -d '{"url":"https://www.sklep.pl/kategoria"}'
# → 201 {"categoryId":2}
```

**Odczyt danych:**
```bash
# lista hostów
curl -s http://localhost:8080/api/hosts
# → ["www.mediaexpert.pl"]

# kategorie hosta
curl -s http://localhost:8080/api/hosts/www.mediaexpert.pl/categories
# → [{"id":1,"url":"https://www.mediaexpert.pl/.../kamery-ip","scrapedAt":"2026-12-07T20:50:04Z"}]

# filtry kategorii (w kolejności ze strony)
curl -s http://localhost:8080/api/categories/1/filters | jq .
# → {"host":"www.mediaexpert.pl","url":"...","scrapedAt":"...","filters":[
#      {"name":"MARKA","position":5,"values":[
#        {"value":"TP-LINK","position":1,"count":47},
#        {"value":"XIAOMI","position":2,"count":24}, ...]}, ...]}
```

Kody błędów: `422` brak konfiguracji selektorów dla hosta lub nie znaleziono filtrów na stronie,
`403` strona wymaga weryfikacji antybotowej (użyj importu), `502` nie udało się pobrać strony (szczegóły i zrzut ekranu w `debug/`).

## Dodawanie sklepu

Dopisz hosta w `scraper.hosts` w `application.yml` z selektorami CSS. Klucz hosta musi mieć postać
`"[www.sklep.pl]"` (cudzysłów i nawiasy), inaczej Spring rozbije go po kropkach i konfiguracja się nie zwiąże.

```yaml
scraper:
  hosts:
    "[www.mediaexpert.pl]":
      filter-group: ".filter-group"            # jedna grupa filtrów
      filter-name: ".header .title .text"      # nazwa filtra
      value-item: ".filter-item"               # jedna wartość
      value-name: ".filter-name"               # nazwa wartości
      value-count: ".count"                    # licznik "(47)"
      wait-for: ".filter-group .filter-item"
      expand: "button[data-cy='showMoreItemsFilterLink']"   # "Pokaż więcej" (opcjonalny)
```
Zapisz HTML kategorii, wytnij kilka grup do `src/test/resources/` i dodaj test w `FilterExtractorTest`.

## Sprawdzenie danych w bazie

Przez API (powyżej) albo zapytaniem do H2 (`jdbc:h2:file:./data/filters;AUTO_SERVER=TRUE`, użytkownik i hasło puste):
```sql
select f.position, f.name, count(v.id) from filter f left join filter_value v on v.filter_id = f.id
where f.category_id = 1 group by f.id, f.position, f.name order by f.position;
```
Dla zapisanej strony Kamery IP oczekiwane: 25 filtrów i 81 wartości (po 5 na filtr, bo ukryte wartości nie były rozwinięte).

## Napotkane problemy i decyzje

1. **Weryfikacja antybotowa (Cloudflare Turnstile).** Założenie z wymagań, że blokady scrapowania nie istnieją, okazało się
   nieprawdziwe dla mediaexpert.pl: automatyczne wejście na stronę pokazuje widget „Potwierdź, że jesteś człowiekiem".
   Serwis nie obchodzi ani nie rozwiązuje takich zabezpieczeń. Przy wykryciu weryfikacji `POST /api/scrape` zwraca 403
   z czytelnym komunikatem. Stałe, automatyczne pobieranie z takiego sklepu wymaga zgody sklepu lub oficjalnego źródła danych
   (a przed tym sprawdzenia regulaminu i `robots.txt`).
2. **Konieczność stworzenia narzędzia importu.** Ponieważ automatyczne pobranie z Media Expert jest zablokowane,
   dodano `POST /api/import` oraz skrypt `scripts/import-html.sh`: człowiek zapisuje stronę w przeglądarce,
   a serwis parsuje ją i zapisuje dokładnie tak, jak pobraną automatycznie.
3. **Filtry budowane w JavaScript.** Zwykłe pobranie HTML nie zawiera filtrów, dlatego serwis renderuje stronę w Chromium (Playwright).
   Przy imporcie ręcznym trzeba zapisać zrenderowany DOM (Zapisz jako → „Strona internetowa, tylko HTML" lub skopiowanie z DevTools),
   a nie „Wyświetl źródło strony".
4. **Ukryte wartości („Pokaż więcej").** Domyślnie widocznych jest tylko 5 wartości na filtr. Fetcher klika przyciski rozwijające
   (`expand`), ale na działającej stronie nie zostało to jeszcze zweryfikowane, bo strona jest zablokowana. Przy imporcie ręcznym
   rozwiń filtry w przeglądarce przed zapisaniem.
5. **Selektory.** Klasa `.filter-name` oznacza wartość filtra, a nie jego nazwę. Nazwa filtra jest w `.header .title .text`.
   Selektory dopasowano do zapisanej strony, a test działa na jej fragmencie, więc zmiana markupu sklepu zepsuje test, a nie dopiero działający serwis.
6. **Klucz hosta w YAML.** `www.mediaexpert.pl` bez cudzysłowu i nawiasów nie wiąże się do mapy (kropki rozbijają klucz), stąd `"[www.mediaexpert.pl]"`.
7. **Błędy w pierwszej wersji kodu**, wykryte przy testach: `@Transactional` na metodzie wywoływanej z tej samej klasy nie działało
   (zastąpione `TransactionTemplate`), kolumna `value` jest słowem zastrzeżonym w H2 2.x (kolumna `attribute_value`),
   a liczniki ze spacją niełamliwą („1 234") wymagały usuwania wszystkiego poza cyframi.

## Ograniczenia i dalsze kroki

- Brak historii zmian: każdy import lub pobranie podmienia stan kategorii.
- Adresy kategorii podaje człowiek, serwis nie przechodzi po drzewie kategorii sklepu.
- Pobranie jest synchroniczne i obsługuje jedno żądanie naraz.
- Przed produkcją: migracje Flyway zamiast `ddl-auto: update`, PostgreSQL, Dockerfile.