package pl.fcquests.data;

import net.minecraft.network.FriendlyByteBuf;

import java.util.Objects;

/** Co aktualnie sledzi gracz: misja + (opcjonalny) marker + czy chowac pozostale waypointy. */
public final class TrackedState {
    public static final TrackedState NONE = new TrackedState("", "", false, 0, 0, 0, "minecraft:overworld", false);

    public final String missionId;
    public final String title;
    public final boolean hasMarker;
    public final int x, y, z;
    public final String dim;
    public final boolean hideOthers;

    public TrackedState(String missionId, String title, boolean hasMarker, int x, int y, int z, String dim, boolean hideOthers) {
        this.missionId = missionId;
        this.title = title;
        this.hasMarker = hasMarker;
        this.x = x;
        this.y = y;
        this.z = z;
        this.dim = dim;
        this.hideOthers = hideOthers;
    }

    public boolean isNone() {
        return missionId.isEmpty();
    }

    public String markerKey() {
        return title + "|" + x + "," + y + "," + z + "|" + dim;
    }

    public void write(FriendlyByteBuf b) {
        b.writeUtf(missionId);
        b.writeUtf(title);
        b.writeBoolean(hasMarker);
        b.writeInt(x);
        b.writeInt(y);
        b.writeInt(z);
        b.writeUtf(dim);
        b.writeBoolean(hideOthers);
    }

    public static TrackedState read(FriendlyByteBuf b) {
        return new TrackedState(b.readUtf(), b.readUtf(), b.readBoolean(), b.readInt(), b.readInt(), b.readInt(), b.readUtf(), b.readBoolean());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TrackedState t)) return false;
        return hasMarker == t.hasMarker && x == t.x && y == t.y && z == t.z && hideOthers == t.hideOthers
                && missionId.equals(t.missionId) && title.equals(t.title) && dim.equals(t.dim);
    }

    @Override
    public int hashCode() {
        return Objects.hash(missionId, title, hasMarker, x, y, z, dim, hideOthers);
    }
}
