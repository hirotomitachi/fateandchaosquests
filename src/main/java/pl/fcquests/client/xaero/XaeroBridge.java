package pl.fcquests.client.xaero;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import pl.fcquests.FCQuests;
import pl.fcquests.client.ClientJournalState;
import pl.fcquests.data.TrackedState;
import xaero.common.minimap.waypoints.Waypoint;
import xaero.hud.minimap.BuiltInHudModules;
import xaero.hud.minimap.module.MinimapSession;
import xaero.hud.minimap.waypoint.WaypointColor;
import xaero.hud.minimap.waypoint.WaypointPurpose;
import xaero.hud.minimap.waypoint.thirdparty.ThirdPartyWaypointManager;
import xaero.hud.minimap.waypoint.thirdparty.ThirdPartyWaypoints;
import xaero.hud.minimap.world.MinimapWorld;
import xaero.hud.minimap.world.container.MinimapWorldContainer;

/**
 * Jedyne miejsce, ktore dotyka klas Xaero's Minimap. Marker misji to waypoint "third party"
 * (ten sam mechanizm, ktorego Xaero uzywa dla Waystones): nie zapisuje sie do plikow gracza,
 * jest widoczny na minimapie, w swiecie i na pelnej mapie World Map.
 * Wolane TYLKO gdy zaladowany jest mod xaerominimap.
 */
public final class XaeroBridge {
    public static final ResourceLocation ORIGIN = new ResourceLocation(FCQuests.MODID, "marker");
    private static final String WAYPOINT_ID = "active";

    private static ThirdPartyWaypointManager appliedManager;
    private static String appliedKey;
    private static boolean failed;

    private XaeroBridge() {
    }

    /** Wolane co kilka tickow na kliencie. Samonaprawiajace sie: odtwarza marker po zmianie wymiaru/swiata Xaero. */
    public static void tick() {
        if (failed) {
            return;
        }
        try {
            doTick();
        } catch (Throwable t) {
            failed = true;
            FCQuests.LOGGER.error("[FCQuests] Integracja z Xaero's Minimap wylaczona z powodu bledu (wersja Xaero niezgodna?)", t);
        }
    }

    private static void doTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            appliedManager = null;
            appliedKey = null;
            return;
        }
        MinimapSession session = BuiltInHudModules.MINIMAP.getCurrentSession();
        if (session == null) {
            return;
        }
        MinimapWorld world = session.getWorldManager().getCurrentWorld();
        if (world == null) {
            return;
        }
        MinimapWorldContainer container = world.getContainer();
        if (container == null) {
            return;
        }
        ThirdPartyWaypointManager manager = container.getThirdPartyWaypointManager();

        // Zmienil sie kontener Xaero (inny wymiar/swiat) - posprzataj po starym.
        if (appliedManager != null && appliedManager != manager) {
            appliedManager.clearOrigin(ORIGIN);
            appliedKey = null;
        }
        appliedManager = manager;

        TrackedState t = ClientJournalState.tracked;
        boolean want = t.hasMarker && mc.level.dimension().location().toString().equals(t.dim);

        if (!want) {
            if (appliedKey != null) {
                manager.clearOrigin(ORIGIN);
                appliedKey = null;
                refreshWorldMap();
            }
            return;
        }

        String key = t.markerKey();
        ThirdPartyWaypoints group = manager.get(ORIGIN);
        if (!key.equals(appliedKey) || group.isEmpty()) {
            group.clear();
            Waypoint wp = new Waypoint(t.x, t.y, t.z, t.title, ClientJournalState.markerSymbol,
                    parseColor(ClientJournalState.markerColor), WaypointPurpose.NORMAL);
            group.add(WAYPOINT_ID, wp);
            appliedKey = key;
            refreshWorldMap();
        }
    }

    private static WaypointColor parseColor(String name) {
        try {
            return WaypointColor.valueOf(name.trim().toUpperCase());
        } catch (RuntimeException e) {
            return WaypointColor.YELLOW;
        }
    }

    private static void refreshWorldMap() {
        if (ModList.get().isLoaded("xaeroworldmap")) {
            try {
                WorldMapBridge.refresh();
            } catch (Throwable t) {
                FCQuests.LOGGER.warn("[FCQuests] Nie udalo sie odswiezyc waypointow World Map", t);
            }
        }
    }
}
