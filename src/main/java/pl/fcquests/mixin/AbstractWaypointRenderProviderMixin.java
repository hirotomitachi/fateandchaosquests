package pl.fcquests.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.fcquests.client.xaero.WaypointFilter;
import xaero.common.minimap.waypoints.Waypoint;

import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Wspolny provider waypointow minimapy i rysowania w swiecie. Po zbudowaniu iteratora
 * przebudowujemy go, odfiltrowujac waypointy, ktore maja byc ukryte podczas sledzenia misji.
 * remap = false, bo cel to klasa Xaero (nie Minecraft). Przy niezgodnej wersji Xaero wstrzykniecie
 * po prostu sie nie zastosuje (defaultRequire = 0) - bez crasha.
 */
@Mixin(targets = "xaero.hud.minimap.waypoint.render.AbstractWaypointRenderProvider", remap = false)
public abstract class AbstractWaypointRenderProviderMixin {
    @Shadow
    private Iterator<Waypoint> iterator;

    @Shadow
    @Final
    private List<Waypoint> collectingList;

    @Shadow
    @Final
    public Predicate<Waypoint> filter;

    @Inject(
            method = "begin(Lxaero/hud/minimap/element/render/MinimapElementRenderLocation;Lxaero/hud/minimap/waypoint/render/AbstractWaypointRenderContext;)V",
            at = @At("TAIL"),
            remap = false
    )
    private void fcquests$filterWaypoints(CallbackInfo ci) {
        this.iterator = this.collectingList.stream()
                .filter(this.filter)
                .filter(WaypointFilter::allow)
                .sorted()
                .iterator();
    }
}
