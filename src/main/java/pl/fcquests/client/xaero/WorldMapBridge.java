package pl.fcquests.client.xaero;

import xaero.map.mods.SupportMods;

/** Dotyka klas Xaero's World Map; wolane tylko, gdy mod xaeroworldmap jest zaladowany. */
final class WorldMapBridge {
    private WorldMapBridge() {
    }

    static void refresh() {
        if (SupportMods.minimap() && SupportMods.xaeroMinimap != null) {
            SupportMods.xaeroMinimap.requestWaypointsRefresh();
        }
    }
}
