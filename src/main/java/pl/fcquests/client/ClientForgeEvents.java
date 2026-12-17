package pl.fcquests.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import pl.fcquests.FCQuests;
import pl.fcquests.client.gui.JournalScreen;
import pl.fcquests.client.xaero.XaeroBridge;

/** Zdarzenia magistrali FORGE (tylko klient). */
@Mod.EventBusSubscriber(modid = FCQuests.MODID, value = Dist.CLIENT)
public final class ClientForgeEvents {
    private static int counter = 0;

    private ClientForgeEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        while (ClientModEvents.OPEN_KEY.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                mc.setScreen(new JournalScreen());
            }
        }
        if (++counter >= 10) {
            counter = 0;
            if (ModList.get().isLoaded("xaerominimap")) {
                XaeroBridge.tick();
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientJournalState.reset();
    }
}
