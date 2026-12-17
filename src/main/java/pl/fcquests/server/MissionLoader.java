package pl.fcquests.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import pl.fcquests.FCQuests;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Wczytuje config/fcquests/missions/*.json. Kazdy plik jest parsowany osobno -
 * blad w jednym pliku = ostrzezenie w logu i pominiecie tej misji, nigdy crash.
 */
public final class MissionLoader {
    private MissionLoader() {
    }

    static final class RawSub {
        long ftbQuest;
        String title = "";
        List<String> description = new ArrayList<>();
        boolean descriptionFromFtb;
        boolean hasMarker;
        int x, y, z;
        String dim = "minecraft:overworld";
        Integer radius;
        Boolean clearOnArrival;
    }

    static final class RawMission {
        String file = "";
        String id = "";
        String title = "";
        String icon = "";
        int level = 1;
        List<String> description = new ArrayList<>();
        long startQuest;
        Boolean clearOnArrival;
        Boolean keepHidden;
        List<RawSub> subs = new ArrayList<>();
    }

    static List<RawMission> load(Path dir, Set<String> problems) {
        List<RawMission> out = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        try {
            Files.createDirectories(dir);
            writeExampleIfEmpty(dir);
        } catch (IOException e) {
            problems.add("Nie mozna utworzyc katalogu " + dir + ": " + e.getMessage());
            return out;
        }

        List<Path> files = new ArrayList<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.json")) {
            for (Path p : ds) {
                files.add(p);
            }
        } catch (IOException e) {
            problems.add("Nie mozna odczytac katalogu " + dir + ": " + e.getMessage());
            return out;
        }
        files.sort((a, b) -> a.getFileName().toString().compareToIgnoreCase(b.getFileName().toString()));

        for (Path p : files) {
            String name = p.getFileName().toString();
            try (Reader reader = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
                JsonElement root = JsonParser.parseReader(reader);
                if (!root.isJsonObject()) {
                    throw new IllegalArgumentException("plik musi zawierac obiekt JSON { ... }");
                }
                RawMission m = parse(root.getAsJsonObject(), name);
                if (!ids.add(m.id)) {
                    throw new IllegalArgumentException("powtorzone id misji '" + m.id + "'");
                }
                out.add(m);
            } catch (Exception e) {
                problems.add(name + ": " + e.getMessage());
            }
        }
        return out;
    }

    private static void writeExampleIfEmpty(Path dir) throws IOException {
        Path example = dir.resolve("_example.json.example");
        if (Files.exists(example)) {
            return;
        }
        try (InputStream in = FCQuests.class.getResourceAsStream("/assets/fcquests/example_mission.json")) {
            if (in != null) {
                Files.copy(in, example);
            }
        }
    }

    static RawMission parse(JsonObject o, String file) {
        RawMission m = new RawMission();
        m.file = file;
        m.id = str(o, "id", "").trim();
        if (m.id.isEmpty()) {
            throw new IllegalArgumentException("brak pola 'id'");
        }
        if (!m.id.matches("[A-Za-z0-9_.\\-]+")) {
            throw new IllegalArgumentException("id misji '" + m.id + "' moze zawierac tylko litery, cyfry, _ - .");
        }
        m.title = str(o, "title", "");
        m.level = integer(o, "recommendedLevel", 1);
        m.icon = str(o, "icon", "").trim();
        m.description = lines(o, "description");
        m.startQuest = hex(o, "startQuest");
        m.clearOnArrival = bool(o, "clearMarkerOnArrival");
        m.keepHidden = bool(o, "keepOthersHiddenWithoutMarker");

        JsonArray subs = o.has("subquests") && o.get("subquests").isJsonArray() ? o.getAsJsonArray("subquests") : null;
        if (subs == null || subs.size() == 0) {
            throw new IllegalArgumentException("brak listy 'subquests' (potrzebny co najmniej jeden podquest)");
        }
        int idx = 0;
        for (JsonElement el : subs) {
            idx++;
            if (!el.isJsonObject()) {
                throw new IllegalArgumentException("subquests[" + idx + "] musi byc obiektem");
            }
            m.subs.add(parseSub(el.getAsJsonObject(), idx));
        }
        return m;
    }

    private static RawSub parseSub(JsonObject o, int idx) {
        RawSub s = new RawSub();
        try {
            s.ftbQuest = hex(o, "ftbQuest");
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("subquests[" + idx + "]: " + e.getMessage());
        }
        s.title = str(o, "title", "");
        s.description = lines(o, "description");
        String source = str(o, "descriptionSource", "").trim().toLowerCase();
        s.descriptionFromFtb = source.equals("ftb") || (!source.equals("custom") && s.description.isEmpty());
        s.clearOnArrival = bool(o, "clearMarkerOnArrival");
        if (o.has("arrivalRadius")) {
            s.radius = integer(o, "arrivalRadius", 24);
        }
        if (o.has("marker") && o.get("marker").isJsonObject()) {
            JsonObject mk = o.getAsJsonObject("marker");
            JsonArray pos = mk.has("pos") && mk.get("pos").isJsonArray() ? mk.getAsJsonArray("pos") : null;
            if (pos == null || pos.size() != 3) {
                throw new IllegalArgumentException("subquests[" + idx + "].marker.pos musi miec 3 liczby [x, y, z]");
            }
            try {
                s.x = pos.get(0).getAsInt();
                s.y = pos.get(1).getAsInt();
                s.z = pos.get(2).getAsInt();
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("subquests[" + idx + "].marker.pos zawiera niepoprawna liczbe");
            }
            s.dim = str(mk, "dim", "minecraft:overworld");
            if (ResourceLocation.tryParse(s.dim) == null) {
                throw new IllegalArgumentException("subquests[" + idx + "].marker.dim '" + s.dim + "' nie jest poprawnym ID wymiaru");
            }
            s.hasMarker = true;
        }
        return s;
    }

    // ---- pomocnicze odczyty JSON (wszystkie tolerancyjne) ----

    private static String str(JsonObject o, String key, String def) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : def;
    }

    private static Boolean bool(JsonObject o, String key) {
        JsonElement e = o.get(key);
        if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean()) {
            return e.getAsBoolean();
        }
        return null;
    }

    private static int integer(JsonObject o, String key, int def) {
        JsonElement e = o.get(key);
        if (e != null && e.isJsonPrimitive()) {
            try {
                return e.getAsInt();
            } catch (RuntimeException ex) {
                throw new IllegalArgumentException("pole '" + key + "' musi byc liczba calkowita");
            }
        }
        return def;
    }

    private static List<String> lines(JsonObject o, String key) {
        List<String> out = new ArrayList<>();
        JsonElement e = o.get(key);
        if (e == null || e.isJsonNull()) {
            return out;
        }
        if (e.isJsonArray()) {
            for (JsonElement x : e.getAsJsonArray()) {
                if (x.isJsonPrimitive()) {
                    out.add(x.getAsString());
                }
            }
        } else if (e.isJsonPrimitive()) {
            out.add(e.getAsString());
        }
        return out;
    }

    private static long hex(JsonObject o, String key) {
        String s = str(o, key, "").trim();
        if (s.startsWith("0x") || s.startsWith("0X")) {
            s = s.substring(2);
        }
        if (s.isEmpty()) {
            throw new IllegalArgumentException("brak pola '" + key + "' (ID questa z FTB, szesnastkowo)");
        }
        try {
            return Long.parseUnsignedLong(s, 16);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("pole '" + key + "' = '" + s + "' nie jest poprawnym ID FTB (hex)");
        }
    }
}
