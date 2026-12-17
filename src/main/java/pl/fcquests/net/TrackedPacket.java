package pl.fcquests.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import pl.fcquests.client.ClientHandlers;
import pl.fcquests.data.TrackedState;

import java.util.function.Supplier;

/** Serwer -> klient: aktualnie sledzona misja i marker. */
public final class TrackedPacket {
    public final TrackedState state;

    public TrackedPacket(TrackedState state) {
        this.state = state;
    }

    public static void encode(TrackedPacket p, FriendlyByteBuf b) {
        p.state.write(b);
    }

    public static TrackedPacket decode(FriendlyByteBuf b) {
        return new TrackedPacket(TrackedState.read(b));
    }

    public static void handle(TrackedPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandlers.onTracked(p)));
        ctx.get().setPacketHandled(true);
    }
}
