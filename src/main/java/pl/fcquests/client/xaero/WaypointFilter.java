package pl.fcquests.client.xaero;

import pl.fcquests.client.ClientJournalState;
import pl.fcquests.data.TrackedState;
import xaero.common.minimap.waypoints.Waypoint;

/**
 * Decyduje, czy waypoint ma byc rysowany na minimapie i w swiecie (beamy/kropki).
 * Wolane z mixina. Pelna mapa World Map nie jest filtrowana - tam gracz nadal widzi wszystkie waypointy.
 */
public final class WaypointFilter {
    private WaypointFilter() {
    }

    public static boolean allow(Waypoint wp) {
        try {
            TrackedState t = ClientJournalState.tracked;
            if (!t.hideOthers) {
                return true;
            }
            if (wp.isThirdParty() && XaeroBridge.ORIGIN.equals(wp.getThirdPartyOrigin())) {
                return true;
            }
            return ClientJournalState.isWhitelisted(wp.getName());
        } catch (Throwable ex) {
            return true;
        }
    }
}
