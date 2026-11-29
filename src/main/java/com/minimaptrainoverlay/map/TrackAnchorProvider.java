package com.minimaptrainoverlay.map;

import xaero.hud.minimap.element.render.MinimapElementRenderLocation;
import xaero.hud.minimap.element.render.MinimapElementRenderProvider;

/** Yields exactly one element per frame: the overlay anchor. */
public final class TrackAnchorProvider extends MinimapElementRenderProvider<TrackAnchor, OverlayContext> {
    private boolean emitted;

    @Override
    public void begin(MinimapElementRenderLocation location, OverlayContext context) {
        this.emitted = false;
    }

    @Override
    public boolean hasNext(MinimapElementRenderLocation location, OverlayContext context) {
        return !emitted && context.valid;
    }

    @Override
    public TrackAnchor getNext(MinimapElementRenderLocation location, OverlayContext context) {
        emitted = true;
        return TrackAnchor.INSTANCE;
    }

    @Override
    public void end(MinimapElementRenderLocation location, OverlayContext context) {
        emitted = true;
    }
}
