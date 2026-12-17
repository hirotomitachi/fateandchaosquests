package pl.fcquests.net;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import pl.fcquests.FCQuests;

public final class Net {
    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(FCQuests.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private Net() {
    }

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, SyncMissionsPacket.class, SyncMissionsPacket::encode, SyncMissionsPacket::decode, SyncMissionsPacket::handle);
        CHANNEL.registerMessage(id++, TrackedPacket.class, TrackedPacket::encode, TrackedPacket::decode, TrackedPacket::handle);
        CHANNEL.registerMessage(id++, TrackRequestPacket.class, TrackRequestPacket::encode, TrackRequestPacket::decode, TrackRequestPacket::handle);
    }

    public static void sendTo(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
