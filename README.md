# Fate & Chaos: Quests (Forge 1.20.1, id moda: `fcquests`)

Własny dziennik misji (GUI niezależne od FTB Quests), który łączy **FTB Quests** z **Xaero's Minimap / World Map**:

- misja = zestaw questów FTB (podquestów) + własna konfiguracja (nazwa, poziom, ikona, opis, marker),
- jedna aktywna misja na gracza (albo żadna); jej marker jest widoczny na minimapie, w świecie i na pełnej mapie,
- podczas śledzenia misji pozostałe waypointy znikają z minimapy i z pierwszej osoby (zostają na pełnej mapie),
- whitelista waypointów, które są zawsze widoczne,
- stan jest **per gracz**, nic nie jest wspólne dla serwera.

> **Status:** projekt napisany bez możliwości uruchomienia Minecrafta. Kod dotykający Xaero i FTB skompilował się
> poprawnie z Waszymi JAR-ami (z atrapami klas Minecrafta), ale **pełna kompilacja i test w grze to pierwszy raz u Ciebie**.
> Jeśli build na GitHubie wyrzuci błąd - wklej mi log z zakładki Actions, poprawię.

---

## 1. Kompilacja na GitHubie

1. Utwórz **prywatne** repozytorium na GitHubie i wrzuć do niego całą zawartość tego folderu.
2. Do katalogu `libs/` dodaj JAR-y z Twojej paczki modów (lista w `libs/README.md`):
   Xaero's Minimap, Xaero's World Map, FTB Quests, **FTB Library, FTB Teams, Architectury API**.
   Wersje muszą być te same, których używasz w grze. Zrób commit razem z tymi plikami.
3. Wejdź w zakładkę **Actions** → workflow **Build mod** (uruchamia się sam po pushu, można też ręcznie: *Run workflow*).
4. Po zakończeniu pobierz artefakt **fcquests-jar** → w środku jest `fcquests-1.1.0.jar`.
5. Wrzuć ten plik do folderu `mods` (klient **i** serwer; w singleplayerze wystarczy klient).

Wymagane w grze: Forge 47.x (1.20.1), FTB Quests (+ jego zależności). Opcjonalne: Xaero's Minimap, Xaero's World Map
(bez nich dziennik działa, ale nie ma markerów na mapie).

Lokalnie (opcjonalnie): JDK 17 + Gradle 8.1.1 → `gradle build`, wynik w `build/libs/`.

---

## 2. Jak to skonfigurować w grze (krok po kroku)

### A. Quest startowy w FTB (rozpoczęcie misji przez NPC)

FTB Quests nie sprawdza zwykłych tagów gracza (`/tag`), ale sprawdza **osiągnięcia**. Dlatego:

1. W moda jest gotowe osiągnięcie `fcquests:example_npc_talk` (trigger `minecraft:impossible`, nadawane tylko ręcznie).
   Własne osiągnięcia dodasz w datapacku, np. `data/mojapaczka/advancements/npc/kowal.json`:
   ```json
   { "criteria": { "talked": { "trigger": "minecraft:impossible" } }, "requirements": [ [ "talked" ] ] }
   ```
2. W Easy NPC ustaw w dialogu akcję wykonującą komendę (jeśli Twoja wersja Easy NPC to umożliwia - **sprawdź**):
   `/advancement grant @s only fcquests:example_npc_talk`
   *(Nie zweryfikowałem, z jakim poziomem uprawnień Easy NPC uruchamia komendy - to pierwszy test do zrobienia.)*
3. W FTB Quests utwórz quest z zadaniem **Advancement** wskazującym to osiągnięcie. To jest **quest startowy**.
4. Kolejne etapy to osobne questy FTB (zależne od poprzednich) - to są **podquesty**.

### B. Opis misji w moda

Plik `config/fcquests/missions/<cokolwiek>.json` (jeden plik = jedna misja). Przy pierwszym uruchomieniu powstaje
przykład `_example.json.example` (pliki bez końcówki `.json` są ignorowane).

```json
{
  "id": "zaginiony_mlot",
  "title": "Zaginiony młot",
  "recommendedLevel": 5,
  "icon": "minecraft:iron_sword",
  "description": [ "Opis całej misji (pokazywany m.in. w zakładce Ukończone misje)." ],

  "startQuest": "1A2B3C4D5E6F7A8B",

  "clearMarkerOnArrival": true,
  "keepOthersHiddenWithoutMarker": true,

  "subquests": [
    {
      "ftbQuest": "2B3C4D5E6F7A8B9C",
      "title": "Przybądź do miasta X",
      "description": [ "Własny opis tego podquesta." ],
      "marker": { "pos": [120, 64, -340], "dim": "minecraft:overworld" },
      "arrivalRadius": 30
    },
    {
      "ftbQuest": "3C4D5E6F7A8B9C0D",
      "descriptionSource": "ftb",
      "marker": { "pos": [800, 70, 12] },
      "clearMarkerOnArrival": false
    }
  ]
}
```

| Pole | Znaczenie |
|---|---|
| `id` | **ID misji z tego moda** (tekst: litery, cyfry, `_ - .`). Niezależne od ID z FTB. |
| `startQuest` | **ID questa z FTB** (hex, 16 znaków), którego ukończenie rozpoczyna misję. |
| `ftbQuest` (w podquestach) | **ID questa z FTB** każdego podquesta. Kolejność na liście = kolejność wykonywania. |
| `title` | Nazwa. Pominięta = tytuł z FTB (podquest) / `id` (misja). |
| `recommendedLevel` | Zalecany poziom - tylko wizualnie, służy do sortowania listy. |
| `icon` | ID itemu (vanilla/mody), np. `minecraft:iron_sword`. Tylko wygląd. Błędne ID = brak ikony. |
| `descriptionSource` | `"ftb"` = opis z FTB (czysty tekst), `"custom"` = pole `description`. Domyślnie `custom`, a gdy brak `description` - `ftb`. |
| `marker.pos` / `marker.dim` | Współrzędne i wymiar markera. Brak `marker` = podquest bez markera. |
| `arrivalRadius` | Promień (w poziomie, w blokach) uznania, że gracz dotarł. Domyślnie z `fcquests.toml`. |
| `clearMarkerOnArrival` | `true` = marker znika po dojściu na miejsce; `false` = zostaje do ukończenia podquesta. Per misja lub per podquest. |
| `keepOthersHiddenWithoutMarker` | Gdy aktywna misja nie ma w danej chwili markera: `true` = reszta waypointów dalej ukryta (domyślnie), `false` = wracają. |

**ID questa z FTB** zobaczysz w edytorze FTB (tryb edycji → prawy klik na queście → *Copy ID*) albo przez komendę
`/ftbquests ...`; to szesnastoznakowy kod szesnastkowy.

**Pomocnik:** komenda `/fcq here` wypisuje Twoje współrzędne gotowe do wklejenia w `marker` (kliknij, by skopiować).

Błędny plik, nieistniejące ID FTB, zły item itp. **nie crashują gry** - misja jest po prostu pomijana, a powód widać w logu
i w komendzie `/fcq validate`.

### C. Globalny config

`config/fcquests/fcquests.toml`:

- `autoTrackNewMissions` - nowa misja automatycznie staje się aktywna i wyłącza poprzednią,
- `defaults.*` - domyślne `clearMarkerOnArrival`, `keepOthersHiddenWithoutMarker`, `arrivalRadius`,
- `waypoints.alwaysVisibleWaypoints` - **whitelista**: nazwy waypointów Xaero zawsze widocznych (bez rozróżniania wielkości
  liter, `*` jako wildcard), np. `["Novigrad", "Oxenfurt", "Wielkie Miasto*"]`. Waypointy Xaero nie mają ID - rozpoznajemy je po nazwie
  (tej z menu waypointów Xaero),
- `waypoints.markerColor`, `waypoints.markerSymbol` - wygląd markera misji.

Po zmianach: `/fcq reload` (wymaga uprawnień op).

---

## 3. GUI

Klawisz **J** (zmienisz w Sterowaniu) otwiera okno questów:

- zakładki **QUESTS** / **COMPLETED** (po prawej pole z nickiem, niekliklane),
- lista questów po lewej, posortowana rosnąco po poziomie; **aktywny quest jest zawsze przypięty na górze listy**
  (czarny wiersz), niezależnie od poziomu,
- **jeden klik** = podgląd questa (wiersz robi się szary; jeśli podglądasz quest aktywny, ma biały obrys w środku),
- **dwuklik** w zakładce QUESTS = przełączenie: quest nieaktywny staje się aktywnym, aktywny zostaje odznaczony,
- w środku podquesty: ukończone **pogrubione i z ptaszkiem**, aktualny zwykłym tekstem (kolejne są ukryte aż do odblokowania),
- po prawej opis aktualnego (nieukończonego) podquesta,
- przycisk w prawym dolnym rogu: **TRACK** (ustaw podglądany quest jako aktywny) lub **UNTRACK** (gdy podglądany quest
  jest aktywny); w zakładce COMPLETED jest nieaktywny,
- wszystkie listy się przewijają (kółko / pasek), za długie nazwy przewijają się automatycznie (marquee),
- ukończony quest trafia do zakładki **COMPLETED**, a aktywny quest jest wtedy automatycznie zdejmowany.

### Zmiana wyglądu resourcepackiem

Tekstury (dowolne rozmiary, niekwadratowe) w `assets/fcquests/textures/gui/journal/`:

`frame, tab_active, tab_inactive, tab_static, row, row_hover, row_viewed, row_selected, icon_slot, icon_slot_viewed,
icon_slot_selected, subquest_row, panel_subquests, panel_description, scroll_track, scroll_thumb, button, button_hover, button_disabled`

Rozmiar okna, położenie wszystkich elementów, marginesy rozciągania (9-slice) i kolory tekstu są w
`assets/fcquests/journal_layout.json` - można go nadpisać w resourcepacku. Przeładowanie: **F3 + T**.
Dołączone tekstury to proste placeholdery (czerń/biel), zastąp je własnymi.

---

## 4. Jak to działa (skrót)

- Serwer co `checkIntervalTicks` tickow porównuje postęp FTB Quests gracza z misjami: wykrywa rozpoczęcie misji,
  dotarcie na miejsce i ukończenie, a następnie wysyła klientowi aktywną misję i marker.
- Klient dodaje marker jako waypoint "third party" Xaero (ten sam mechanizm co dla Waystones) - nie zapisuje się w plikach
  gracza i jest widoczny na minimapie, w świecie i na World Map.
- Mixin w `AbstractWaypointRenderProvider` (Xaero) odfiltrowuje pozostałe waypointy z minimapy i świata na czas śledzenia.
  Pełna mapa nie jest filtrowana.
- Jeśli wersja Xaero będzie niezgodna, integracja wyłącza się sama (log w konsoli), a mixin po prostu się nie zastosuje -
  dziennik i FTB nadal działają.

## 5. Znane ograniczenia

- Xaero nie ma oficjalnego API; używamy jego wewnętrznych klas. Po aktualizacji Xaero może być potrzebna poprawka.
  Wersje, dla których pisany: Minimap 26.6.0, World Map 1.47.0, FTB Quests 2001.4.22.
- Postęp w FTB jest per drużyna. Jeśli gracze nie tworzą party, każdy ma własną drużynę jednoosobową (domyślne zachowanie FTB Teams).
- Marker pokazuje się tylko w wymiarze podanym w `marker.dim`.
- Podquesty wykonywane są w kolejności z pliku; pokazywany jest pierwszy nieukończony.
- Opis z FTB (`descriptionSource: ftb`) jest czystym tekstem - obrazki i formatowanie FTB są pomijane.
