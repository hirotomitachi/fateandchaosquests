package pl.fcquests.server;

import dev.ftb.mods.ftbquests.api.FTBQuestsAPI;
import dev.ftb.mods.ftbquests.quest.BaseQuestFile;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import pl.fcquests.FCQuests;
import pl.fcquests.config.JournalConfig;
import pl.fcquests.data.MissionDef;
import pl.fcquests.data.MissionLogic;
import pl.fcquests.data.TrackedState;
import pl.fcquests.net.Net;
import pl.fcquests.net.SyncMissionsPacket;
import pl.fcquests.net.TrackedPacket;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Serce moda po stronie serwera. Co kilka tickow dla kazdego gracza porownuje postep FTB Quests
 * z definicjami misji i aktualizuje: rozpoczete misje, aktywna misje, dotarcie na miejsce i marker.
 */
public final class JournalService {
    private static final Map<UUID, TrackedState> lastTracked = new HashMap<>();
    private static final Map<UUID, Integer> lastSyncToken = new HashMap<>();

    private JournalService() {
    }

    public static void onLogin(ServerPlayer player) {
        lastTracked.remove(player.getUUID());
        lastSyncToken.remove(player.getUUID());
        reconcile(player);
    }

    public static void onLogout(UUID id) {
        lastTracked.remove(id);
        lastSyncToken.remove(id);
    }

    /** Wymusza ponowne wyslanie danych wszystkim graczom (po /fcq reload). */
    public static void resyncAll(MinecraftServer server) {
        lastTracked.clear();
        lastSyncToken.clear();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            reconcile(p);
        }
    }

    public static void tickAll(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            try {
                reconcile(p);
            } catch (Exception e) {
                FCQuests.LOGGER.error("[FCQuests] Blad przy sprawdzaniu gracza {}", p.getName().getString(), e);
            }
        }
    }

    /** Zadanie gracza z GUI: sledz misje (id) albo przestan sledzic (puste id). */
    public static void handleTrackRequest(ServerPlayer player, String missionId) {
        PlayerJournal pj = PlayerJournal.load(player);
        if (missionId == null || missionId.isEmpty()) {
            pj.active = "";
        } else {
            BaseQuestFile file = FTBQuestsAPI.api().getQuestFile(false);
            TeamData data = safeData(player);
            if (file == null || data == null) {
                return;
            }
            MissionDef target = find(MissionRegistry.usable(file), missionId);
            if (target == null || !MissionLogic.started(target, file, data) || MissionLogic.complete(target, file, data)) {
                return;
            }
            pj.active = target.id;
        }
        pj.save(player);
        reconcile(player);
    }

    public static void reconcile(ServerPlayer player) {
        BaseQuestFile file = FTBQuestsAPI.api().getQuestFile(false);
        if (file == null) {
            return;
        }
        List<MissionDef> missions = MissionRegistry.usable(file);
        TeamData data = safeData(player);
        if (data == null) {
            return;
        }

        sendSyncIfNeeded(player, file, missions);

        PlayerJournal pj = PlayerJournal.load(player);
        boolean dirty = false;

        // 1. Wykryj nowo rozpoczete misje (ukonczony quest startowy).
        MissionDef newlyStarted = null;
        for (MissionDef m : missions) {
            if (!pj.started.contains(m.id) && MissionLogic.started(m, file, data)) {
                pj.started.add(m.id);
                dirty = true;
                if (pj.initialized) {
                    newlyStarted = m;
                }
            }
        }
        if (!pj.initialized) {
            pj.initialized = true;
            dirty = true;
        }
        if (newlyStarted != null && JournalConfig.AUTO_TRACK.get()) {
            pj.active = newlyStarted.id;
            dirty = true;
        }

        // 2. Aktywna misja musi byc rozpoczeta i nieukonczona.
        MissionDef active = pj.active.isEmpty() ? null : find(missions, pj.active);
        if (active != null && (!MissionLogic.started(active, file, data) || MissionLogic.complete(active, file, data))) {
            active = null;
        }
        if (active == null && !pj.active.isEmpty()) {
            pj.active = "";
            dirty = true;
        }

        // 3. Wylicz marker / dotarcie.
        TrackedState tracked = TrackedState.NONE;
        if (active != null) {
            int idx = MissionLogic.currentIndex(active, file, data);
            if (idx >= 0) {
                MissionDef.Sub sub = active.subs.get(idx);
                String key = active.id + "/" + Long.toHexString(sub.ftbQuest);
                if (sub.hasMarker && !pj.arrived.contains(key) && inRange(player, sub)) {
                    pj.arrived.add(key);
                    dirty = true;
                }
                boolean arrived = pj.arrived.contains(key);
                boolean showMarker = sub.hasMarker && !(sub.clearOnArrival && arrived);
                boolean hideOthers = showMarker || active.keepHidden;
                tracked = new TrackedState(active.id, sub.title, showMarker, sub.x, sub.y, sub.z, sub.dim, hideOthers);
            }
        }

        if (dirty) {
            pj.save(player);
        }

        TrackedState previous = lastTracked.get(player.getUUID());
        if (!tracked.equals(previous)) {
            lastTracked.put(player.getUUID(), tracked);
            Net.sendTo(player, new TrackedPacket(tracked));
        }
    }

    private static void sendSyncIfNeeded(ServerPlayer player, BaseQuestFile file, List<MissionDef> missions) {
        List<String> whitelist = new ArrayList<>(JournalConfig.ALWAYS_VISIBLE_WAYPOINTS.get());
        String color = JournalConfig.MARKER_COLOR.get();
        String symbol = JournalConfig.MARKER_SYMBOL.get();
        int token = Objects.hash(MissionRegistry.version(), System.identityHashCode(file), missions.size(), whitelist, color, symbol);
        Integer last = lastSyncToken.get(player.getUUID());
        if (last == null || last != token) {
            lastSyncToken.put(player.getUUID(), token);
            Net.sendTo(player, new SyncMissionsPacket(missions, whitelist, color, symbol));
        }
    }

    private static boolean inRange(ServerPlayer player, MissionDef.Sub sub) {
        if (!player.level().dimension().location().toString().equals(sub.dim)) {
            return false;
        }
        double dx = player.getX() - (sub.x + 0.5);
        double dz = player.getZ() - (sub.z + 0.5);
        return dx * dx + dz * dz <= (double) sub.radius * sub.radius;
    }

    private static MissionDef find(List<MissionDef> list, String id) {
        for (MissionDef m : list) {
            if (m.id.equals(id)) {
                return m;
            }
        }
        return null;
    }

    private static TeamData safeData(ServerPlayer player) {
        try {
            return TeamData.get(player);
        } catch (Exception e) {
            return null;
        }
    }
}
