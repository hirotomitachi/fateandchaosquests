package pl.fcquests.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import pl.fcquests.server.JournalService;

import java.util.function.Supplier;

/** Klient -> serwer: sledz misje o danym id; puste id = przestan sledzic. */
public final class TrackRequestPacket {
    public final String missionId;

    public TrackRequestPacket(String missionId) {
        this.missionId = missionId;
    }

    public static void encode(TrackRequestPacket p, FriendlyByteBuf b) {
        b.writeUtf(p.missionId, 128);
    }

    public static TrackRequestPacket decode(FriendlyByteBuf b) {
        return new TrackRequestPacket(b.readUtf(128));
    }

    public static void handle(TrackRequestPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender != null) {
                JournalService.handleTrackRequest(sender, p.missionId);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
