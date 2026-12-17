package pl.fcquests.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/** Globalna konfiguracja (config/fcquests/fcquests.toml). Wartosci per misja sa w config/fcquests/missions/*.json. */
public final class JournalConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue AUTO_TRACK;
    public static final ForgeConfigSpec.BooleanValue DEFAULT_CLEAR_MARKER_ON_ARRIVAL;
    public static final ForgeConfigSpec.BooleanValue DEFAULT_KEEP_OTHERS_HIDDEN_WITHOUT_MARKER;
    public static final ForgeConfigSpec.IntValue DEFAULT_ARRIVAL_RADIUS;
    public static final ForgeConfigSpec.IntValue CHECK_INTERVAL_TICKS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ALWAYS_VISIBLE_WAYPOINTS;
    public static final ForgeConfigSpec.ConfigValue<String> MARKER_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> MARKER_SYMBOL;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("Domyslne wartosci. Kazda misja moze je nadpisac w swoim pliku JSON.").push("defaults");
        DEFAULT_CLEAR_MARKER_ON_ARRIVAL = b
                .comment("true = marker znika, gdy gracz dojdzie na miejsce podquesta.",
                        "false = marker zostaje do ukonczenia podquesta (zmiana markera nastepuje wraz z kolejnym podquestem).")
                .define("clearMarkerOnArrival", true);
        DEFAULT_KEEP_OTHERS_HIDDEN_WITHOUT_MARKER = b
                .comment("Gdy sledzona misja nie ma w tej chwili markera (np. po dojsciu na miejsce):",
                        "true = pozostale waypointy dalej sa ukryte (tylko pelna mapa), false = wracaja.")
                .define("keepOthersHiddenWithoutMarker", true);
        DEFAULT_ARRIVAL_RADIUS = b
                .comment("Domyslny promien (w blokach, w poziomie), w ktorym uznaje sie, ze gracz dotarl na miejsce.")
                .defineInRange("arrivalRadius", 24, 1, 1024);
        b.pop();

        b.push("general");
        AUTO_TRACK = b
                .comment("Czy nowo rozpoczeta misja ma sie automatycznie ustawiac jako aktywna (i wylaczac poprzednia).")
                .define("autoTrackNewMissions", true);
        CHECK_INTERVAL_TICKS = b
                .comment("Co ile tickow serwer sprawdza postep graczy (20 ticks = 1 sekunda).")
                .defineInRange("checkIntervalTicks", 10, 1, 200);
        b.pop();

        b.push("waypoints");
        ALWAYS_VISIBLE_WAYPOINTS = b
                .comment("Nazwy waypointow Xaero, ktore maja byc ZAWSZE widoczne (minimapa, swiat, pelna mapa),",
                        "nawet gdy gracz sledzi misje. Nie rozroznia wielkosci liter. Gwiazdka * dziala jak wildcard,",
                        "np. [\"Novigrad\", \"Oxenfurt\", \"Wielkie Miasto*\"]. Waypointy Xaero nie maja ID - rozpoznajemy je po nazwie.")
                .defineList("alwaysVisibleWaypoints", List.of(), o -> o instanceof String);
        MARKER_COLOR = b
                .comment("Kolor markera misji. Dozwolone: BLACK, DARK_BLUE, DARK_GREEN, DARK_AQUA, DARK_RED, DARK_PURPLE, GOLD, GRAY,",
                        "DARK_GRAY, BLUE, GREEN, AQUA, RED, PURPLE, YELLOW, WHITE, MAGENTA, LIGHT_BLUE, LIME, PINK, BROWN")
                .define("markerColor", "YELLOW");
        MARKER_SYMBOL = b
                .comment("Symbol (1-2 znaki) widoczny na markerze misji.")
                .define("markerSymbol", "!");
        b.pop();

        SPEC = b.build();
    }

    private JournalConfig() {
    }
}
