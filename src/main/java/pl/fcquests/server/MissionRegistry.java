package pl.fcquests.server;

import dev.ftb.mods.ftbquests.quest.BaseQuestFile;
import dev.ftb.mods.ftbquests.quest.Quest;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import pl.fcquests.FCQuests;
import pl.fcquests.config.JournalConfig;
import pl.fcquests.data.MissionDef;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Przechowuje wczytane misje i buduje z nich uzyteczne (zwalidowane z FTB) definicje. */
public final class MissionRegistry {
    private static List<MissionLoader.RawMission> raws = List.of();
    private static boolean loaded = false;
    private static int version = 0;

    private static final Set<String> loadProblems = new LinkedHashSet<>();
    private static final Set<String> buildProblems = new LinkedHashSet<>();

    private static BaseQuestFile cachedFile;
    private static int cachedVersion = -1;
    private static List<MissionDef> cached = List.of();

    private MissionRegistry() {
    }

    public static synchronized void reload() {
        loadProblems.clear();
        raws = MissionLoader.load(FCQuests.configDir().resolve("missions"), loadProblems);
        for (String p : loadProblems) {
            FCQuests.LOGGER.warn("[FCQuests] {}", p);
        }
        loaded = true;
        version++;
        cachedFile = null;
        FCQuests.LOGGER.info("[FCQuests] Wczytano {} misji z plikow.", raws.size());
    }

    public static synchronized void ensureLoaded() {
        if (!loaded) {
            reload();
        }
    }

    public static synchronized int version() {
        return version;
    }

    /** Lista problemow (ladowanie plikow + walidacja z FTB). */
    public static synchronized List<String> problems() {
        List<String> all = new ArrayList<>(loadProblems);
        all.addAll(buildProblems);
        return all;
    }

    /** Misje, ktore przeszly walidacje wzgledem aktualnego pliku questow FTB. Wynik jest cache'owany. */
    public static synchronized List<MissionDef> usable(BaseQuestFile file) {
        ensureLoaded();
        if (file == null || file.isLoading()) {
            return List.of();
        }
        if (file == cachedFile && cachedVersion == version) {
            return cached;
        }
        buildProblems.clear();
        List<MissionDef> out = new ArrayList<>();
        for (MissionLoader.RawMission r : raws) {
            try {
                MissionDef m = build(r, file);
                if (m != null) {
                    out.add(m);
                }
            } catch (Exception e) {
                buildProblems.add(r.file + ": " + e);
            }
        }
        for (String p : buildProblems) {
            FCQuests.LOGGER.warn("[FCQuests] {}", p);
        }
        cachedFile = file;
        cachedVersion = version;
        cached = List.copyOf(out);
        return cached;
    }

    private static MissionDef build(MissionLoader.RawMission r, BaseQuestFile file) {
        Quest start = file.getQuest(r.startQuest);
        if (start == null) {
            buildProblems.add(r.file + ": quest startowy " + Long.toHexString(r.startQuest).toUpperCase() + " nie istnieje w FTB Quests - misja pominieta");
            return null;
        }

        MissionDef m = new MissionDef();
        m.id = r.id;
        m.title = r.title.isEmpty() ? r.id : r.title;
        m.level = r.level;
        m.description = new ArrayList<>(r.description);
        m.startQuest = r.startQuest;
        m.clearOnArrival = r.clearOnArrival != null ? r.clearOnArrival : JournalConfig.DEFAULT_CLEAR_MARKER_ON_ARRIVAL.get();
        m.keepHidden = r.keepHidden != null ? r.keepHidden : JournalConfig.DEFAULT_KEEP_OTHERS_HIDDEN_WITHOUT_MARKER.get();

        m.icon = "";
        if (!r.icon.isEmpty()) {
            ResourceLocation rl = ResourceLocation.tryParse(r.icon);
            if (rl != null && ForgeRegistries.ITEMS.containsKey(rl)) {
                m.icon = rl.toString();
            } else {
                buildProblems.add(r.file + ": nieznany item w polu 'icon': '" + r.icon + "' (misja pokazana bez ikony)");
            }
        }

        int defRadius = JournalConfig.DEFAULT_ARRIVAL_RADIUS.get();
        for (MissionLoader.RawSub rs : r.subs) {
            Quest q = file.getQuest(rs.ftbQuest);
            if (q == null) {
                buildProblems.add(r.file + ": podquest " + Long.toHexString(rs.ftbQuest).toUpperCase() + " nie istnieje w FTB Quests - misja pominieta");
                return null;
            }
            MissionDef.Sub s = new MissionDef.Sub();
            s.ftbQuest = rs.ftbQuest;
            s.title = rs.title.isEmpty() ? q.getTitle().getString() : rs.title;
            if (rs.descriptionFromFtb) {
                for (String line : q.getRawDescription()) {
                    s.description.add(clean(line));
                }
            } else {
                s.description = new ArrayList<>(rs.description);
            }
            s.hasMarker = rs.hasMarker;
            s.x = rs.x;
            s.y = rs.y;
            s.z = rs.z;
            s.dim = rs.dim;
            s.radius = rs.radius != null ? Math.max(1, rs.radius) : defRadius;
            s.clearOnArrival = rs.clearOnArrival != null ? rs.clearOnArrival : m.clearOnArrival;
            m.subs.add(s);
        }
        return m;
    }

    /** Usuwa znaczniki formatowania FTB ({image:...}, &amp;c itd.) - w dzienniku pokazujemy czysty tekst. */
    static String clean(String s) {
        if (s == null) {
            return "";
        }
        return s.replaceAll("\\{[^}]*\\}", "").replaceAll("&[0-9a-fk-orA-FK-OR]", "").trim();
    }
}
