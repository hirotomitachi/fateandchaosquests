package pl.fcquests.data;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/** Gotowa (zwalidowana) definicja misji. Serwer buduje ja z JSON + FTB i wysyla klientowi. */
public final class MissionDef {
    public String id = "";
    public String title = "";
    public String icon = "";
    public int level = 1;
    public List<String> description = new ArrayList<>();
    public long startQuest;
    public boolean clearOnArrival = true;
    public boolean keepHidden = true;
    public List<Sub> subs = new ArrayList<>();

    public static final class Sub {
        public long ftbQuest;
        public String title = "";
        public List<String> description = new ArrayList<>();
        public boolean hasMarker;
        public int x, y, z;
        public String dim = "minecraft:overworld";
        public int radius = 24;
        public boolean clearOnArrival = true;

        void write(FriendlyByteBuf b) {
            b.writeLong(ftbQuest);
            b.writeUtf(title);
            writeLines(b, description);
            b.writeBoolean(hasMarker);
            b.writeInt(x);
            b.writeInt(y);
            b.writeInt(z);
            b.writeUtf(dim);
            b.writeVarInt(radius);
            b.writeBoolean(clearOnArrival);
        }

        static Sub read(FriendlyByteBuf b) {
            Sub s = new Sub();
            s.ftbQuest = b.readLong();
            s.title = b.readUtf();
            s.description = readLines(b);
            s.hasMarker = b.readBoolean();
            s.x = b.readInt();
            s.y = b.readInt();
            s.z = b.readInt();
            s.dim = b.readUtf();
            s.radius = b.readVarInt();
            s.clearOnArrival = b.readBoolean();
            return s;
        }
    }

    public void write(FriendlyByteBuf b) {
        b.writeUtf(id);
        b.writeUtf(title);
        b.writeUtf(icon);
        b.writeVarInt(level);
        writeLines(b, description);
        b.writeLong(startQuest);
        b.writeBoolean(clearOnArrival);
        b.writeBoolean(keepHidden);
        b.writeVarInt(subs.size());
        for (Sub s : subs) {
            s.write(b);
        }
    }

    public static MissionDef read(FriendlyByteBuf b) {
        MissionDef m = new MissionDef();
        m.id = b.readUtf();
        m.title = b.readUtf();
        m.icon = b.readUtf();
        m.level = b.readVarInt();
        m.description = readLines(b);
        m.startQuest = b.readLong();
        m.clearOnArrival = b.readBoolean();
        m.keepHidden = b.readBoolean();
        int n = b.readVarInt();
        for (int i = 0; i < n; i++) {
            m.subs.add(Sub.read(b));
        }
        return m;
    }

    static void writeLines(FriendlyByteBuf b, List<String> lines) {
        b.writeVarInt(lines.size());
        for (String l : lines) {
            b.writeUtf(l);
        }
    }

    static List<String> readLines(FriendlyByteBuf b) {
        int n = b.readVarInt();
        List<String> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            out.add(b.readUtf());
        }
        return out;
    }
}
