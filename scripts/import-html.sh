#!/usr/bin/env bash
# Importuje zapisany z przeglądarki HTML strony kategorii do serwisu i wyświetla zapisane filtry.
#
# Użycie (z katalogu głównego projektu, tam gdzie pom.xml):
#   scripts/import-html.sh [plik.html] [url-kategorii]
#
# Zmienne:
#   BASE_URL  adres serwisu (domyślnie http://localhost:8080)
#
# Przykład:
#   scripts/import-html.sh "samples/Kamery IP - niskie ceny i setki opinii w Media Expert.html" \
#     https://www.mediaexpert.pl/komputery-i-tablety/urzadzenia-sieciowe/kamery-ip

set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
FILE="${1:-samples/Kamery IP - niskie ceny i setki opinii w Media Expert.html}"
CATEGORY_URL="${2:-https://www.mediaexpert.pl/komputery-i-tablety/urzadzenia-sieciowe/kamery-ip}"

if [[ ! -f "$FILE" ]]; then
  echo "Nie znaleziono pliku: $FILE (uruchom skrypt z katalogu projektu lub podaj pełną ścieżkę)" >&2
  exit 1
fi

urlencode() {
  python3 -c 'import sys, urllib.parse; print(urllib.parse.quote(sys.argv[1], safe=""))' "$1" 2>/dev/null \
    || printf '%s' "$1"
}

pretty() {
  if command -v jq >/dev/null 2>&1; then jq .; else cat; fi
}

tmp="$(mktemp)"
trap 'rm -f "$tmp"' EXIT

echo "→ POST $BASE_URL/api/import  (plik: $FILE)"
status="$(curl --silent --show-error --output "$tmp" --write-out '%{http_code}' \
  -X POST "$BASE_URL/api/import?url=$(urlencode "$CATEGORY_URL")" \
  -H 'Content-Type: text/html' \
  --data-binary @"$FILE")"

echo "← HTTP $status"
pretty < "$tmp"

if [[ "$status" != "201" ]]; then
  exit 1
fi

category_id="$(sed -n 's/.*"categoryId":\([0-9]*\).*/\1/p' "$tmp")"
echo
echo "→ GET $BASE_URL/api/categories/$category_id/filters"
curl --silent --show-error "$BASE_URL/api/categories/$category_id/filters" | pretty