package pl.fcquests.server;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.LinkedHashSet;
import java.util.Set;

/** Stan dziennika zapisany razem z graczem (persistent data, przezywa smierc). */
final class PlayerJournal {
    private static final String ROOT = "fcquests";

    boolean initialized;
    String active = "";
    final Set<String> started = new LinkedHashSet<>();
    final Set<String> arrived = new LinkedHashSet<>();

    static PlayerJournal load(ServerPlayer player) {
        PlayerJournal pj = new PlayerJournal();
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag t = persisted.getCompound(ROOT);
        pj.initialized = t.getBoolean("Initialized");
        pj.active = t.getString("Active");
        readList(t, "Started", pj.started);
        readList(t, "Arrived", pj.arrived);
        return pj;
    }

    void save(ServerPlayer player) {
        CompoundTag t = new CompoundTag();
        t.putBoolean("Initialized", initialized);
        t.putString("Active", active);
        writeList(t, "Started", started);
        writeList(t, "Arrived", arrived);

        CompoundTag root = player.getPersistentData();
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put(ROOT, t);
        root.put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static void readList(CompoundTag t, String key, Set<String> out) {
        ListTag list = t.getList(key, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            out.add(list.getString(i));
        }
    }

    private static void writeList(CompoundTag t, String key, Set<String> values) {
        ListTag list = new ListTag();
        for (String v : values) {
            list.add(StringTag.valueOf(v));
        }
        t.put(key, list);
    }
}
