package pl.fcquests.client;

import pl.fcquests.net.SyncMissionsPacket;
import pl.fcquests.net.TrackedPacket;

/** Wywolywane tylko na kliencie (przez DistExecutor). */
public final class ClientHandlers {
    private ClientHandlers() {
    }

    public static void onSync(SyncMissionsPacket p) {
        ClientJournalState.setSync(p.missions, p.whitelist, p.markerColor, p.markerSymbol);
    }

    public static void onTracked(TrackedPacket p) {
        ClientJournalState.tracked = p.state;
    }
}
