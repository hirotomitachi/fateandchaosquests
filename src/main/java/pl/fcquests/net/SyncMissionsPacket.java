package pl.fcquests.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import pl.fcquests.client.ClientHandlers;
import pl.fcquests.data.MissionDef;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Serwer -> klient: definicje misji + ustawienia globalne. */
public final class SyncMissionsPacket {
    public final List<MissionDef> missions;
    public final List<String> whitelist;
    public final String markerColor;
    public final String markerSymbol;

    public SyncMissionsPacket(List<MissionDef> missions, List<String> whitelist, String markerColor, String markerSymbol) {
        this.missions = missions;
        this.whitelist = whitelist;
        this.markerColor = markerColor;
        this.markerSymbol = markerSymbol;
    }

    public static void encode(SyncMissionsPacket p, FriendlyByteBuf b) {
        b.writeVarInt(p.missions.size());
        for (MissionDef m : p.missions) {
            m.write(b);
        }
        b.writeVarInt(p.whitelist.size());
        for (String s : p.whitelist) {
            b.writeUtf(s);
        }
        b.writeUtf(p.markerColor);
        b.writeUtf(p.markerSymbol);
    }

    public static SyncMissionsPacket decode(FriendlyByteBuf b) {
        int n = b.readVarInt();
        List<MissionDef> missions = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            missions.add(MissionDef.read(b));
        }
        int w = b.readVarInt();
        List<String> whitelist = new ArrayList<>(w);
        for (int i = 0; i < w; i++) {
            whitelist.add(b.readUtf());
        }
        return new SyncMissionsPacket(missions, whitelist, b.readUtf(), b.readUtf());
    }

    public static void handle(SyncMissionsPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandlers.onSync(p)));
        ctx.get().setPacketHandled(true);
    }
}
