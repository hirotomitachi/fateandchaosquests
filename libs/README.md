# libs/ - JAR-y modow potrzebne do KOMPILACJI

Wrzuc tutaj (obok tego pliku) JAR-y **dokladnie z Twojej paczki modow** (te same wersje, ktorych uzywasz w grze):

| Mod | Przyklad nazwy pliku |
|---|---|
| Xaero's Minimap | `xaerominimap-forge-1.20.1-26.6.0.jar` |
| Xaero's World Map | `xaeroworldmap-forge-1.20.1-1.47.0.jar` |
| FTB Quests | `ftb-quests-forge-2001.4.22.jar` |
| FTB Library | `ftb-library-forge-2001.2.x.jar` |
| FTB Teams | `ftb-teams-forge-2001.x.jar` |
| Architectury API | `architectury-9.x.x-forge.jar` |

Pierwsze trzy juz wyslales. Pozostale trzy (FTB Library, FTB Teams, Architectury) sa wymagane przez FTB Quests,
wiec na pewno masz je w folderze `mods` swojej paczki.

`xaerolib` wypakuje sie automatycznie z JAR-a Xaero's Minimap (jest w nim dolaczony), nie musisz go dodawac.

Te JAR-y sluza **tylko do kompilacji** (compileOnly) - nie trafiaja do gotowego moda.

**Wazne:** ponizsze mody maja licencje "All Rights Reserved". Trzymaj repozytorium na GitHubie jako **prywatne**.
