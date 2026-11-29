package com.minimaptrainoverlay.map;

import com.minimaptrainoverlay.MinimapTrainOverlay;

/**
 * Registers the overlay renderer into Xaero's Minimap.
 *
 * <p>Xaero builds its HUD handlers during its own client setup, and the relative order of mod setup
 * is not guaranteed, so this retries on the client tick until the handler exists.</p>
 */
public final class MinimapHook {
    private static boolean attached;
    private static int attempts;
    private static boolean loggedFailure;

    private MinimapHook() {}

    public static boolean isAttached() {
        return attached;
    }

    public static void tick() {
        if (attached) {
            return;
        }
        attempts++;
        try {
            Object minimap = xaero.common.HudMod.INSTANCE.getMinimap();
            if (minimap == null) {
                return;
            }
            Object handler = ((xaero.hud.minimap.Minimap) minimap).getOverMapRendererHandler();
            if (handler == null) {
                return;
            }
            ((xaero.hud.minimap.element.render.over.MinimapElementOverMapRendererHandler) handler)
                    .add(new TrainOverlayRenderer(handler));
            attached = true;
            org.slf4j.LoggerFactory.getLogger(MinimapTrainOverlay.MODID)
                    .info("[xto] hooked into Xaero's Minimap over-map handler: {}", handler.getClass().getName());
        } catch (Throwable t) {
            if (!loggedFailure && attempts > 200) {
                loggedFailure = true;
                org.slf4j.LoggerFactory.getLogger(MinimapTrainOverlay.MODID)
                        .warn("Could not hook into Xaero's Minimap: {}", t.toString());
            }
        }
    }
}
