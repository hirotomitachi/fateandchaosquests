#!/usr/bin/env bash
# Sprawdza, czy w libs/ sa JAR-y modow potrzebne do kompilacji.
set -u
missing=0
check() {
  local label="$1" pattern="$2"
  if ls libs 2>/dev/null | grep -qi -- "$pattern"; then
    echo "OK      $label"
  else
    echo "BRAK    $label  (szukam pliku pasujacego do: *$pattern*.jar w libs/)"
    missing=1
  fi
}
check "Xaero's Minimap"      "xaerominimap"
check "Xaero's World Map"    "xaeroworldmap"
check "FTB Quests"           "ftb-quests"
check "FTB Library"          "ftb-library"
check "FTB Teams"            "ftb-teams"
check "Architectury API"     "architectury"
if [ "$missing" -ne 0 ]; then
  echo
  echo "Dodaj brakujace JAR-y z Twojej paczki modow do katalogu libs/ i zrob commit."
  echo "Szczegoly: libs/README.md"
  exit 1
fi
