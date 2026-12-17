package pl.fcquests.client;

import pl.fcquests.data.MissionDef;
import pl.fcquests.data.TrackedState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Stan dziennika po stronie klienta (wypelniany pakietami z serwera). Bez zadnych zaleznosci od Xaero. */
public final class ClientJournalState {
    public static volatile List<MissionDef> missions = List.of();
    public static volatile TrackedState tracked = TrackedState.NONE;
    public static volatile String markerColor = "YELLOW";
    public static volatile String markerSymbol = "!";
    private static volatile List<Pattern> whitelist = List.of();

    private ClientJournalState() {
    }

    public static void setSync(List<MissionDef> newMissions, List<String> newWhitelist, String color, String symbol) {
        missions = newMissions;
        markerColor = color;
        markerSymbol = symbol;
        List<Pattern> patterns = new ArrayList<>();
        for (String w : newWhitelist) {
            if (w == null || w.isBlank()) {
                continue;
            }
            StringBuilder regex = new StringBuilder();
            String[] parts = w.trim().toLowerCase(Locale.ROOT).split("\\*", -1);
            for (int i = 0; i < parts.length; i++) {
                if (i > 0) {
                    regex.append(".*");
                }
                regex.append(Pattern.quote(parts[i]));
            }
            patterns.add(Pattern.compile(regex.toString()));
        }
        whitelist = patterns;
    }

    public static boolean isWhitelisted(String waypointName) {
        if (waypointName == null) {
            return false;
        }
        String n = waypointName.trim().toLowerCase(Locale.ROOT);
        for (Pattern p : whitelist) {
            if (p.matcher(n).matches()) {
                return true;
            }
        }
        return false;
    }

    public static void reset() {
        missions = List.of();
        tracked = TrackedState.NONE;
        whitelist = List.of();
    }
}
