package com.minimaptrainoverlay.map;

import net.minecraft.client.Minecraft;

import xaero.hud.minimap.element.render.MinimapElementReader;
import xaero.hud.minimap.element.render.MinimapElementRenderInfo;

/**
 * Places the single overlay element on the minimap centre (world position of the map focus) and
 * declines every interaction feature: the overlay is decoration, not a clickable marker.
 */
public final class TrackAnchorReader extends MinimapElementReader<TrackAnchor, OverlayContext> {
    @Override
    public boolean isHidden(TrackAnchor element, OverlayContext context) {
        return false;
    }

    @Override
    public double getRenderX(TrackAnchor element, OverlayContext context, float partialTicks) {
        return context.anchorX;
    }

    @Override
    public double getRenderY(TrackAnchor element, OverlayContext context, float partialTicks) {
        return 0.0;
    }

    @Override
    public double getRenderZ(TrackAnchor element, OverlayContext context, float partialTicks) {
        return context.anchorZ;
    }

    @Override
    public double getCoordinateScale(TrackAnchor element, OverlayContext context, MinimapElementRenderInfo info) {
        // Keep the handler's coordinate multiplier at exactly 1.0 so our element stays on the anchor.
        return info.backgroundCoordinateScale;
    }

    @Override
    public boolean shouldScalePartialCoordinates(TrackAnchor element, OverlayContext context, MinimapElementRenderInfo info) {
        return false;
    }

    @Override
    public int getInteractionBoxLeft(TrackAnchor element, OverlayContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getInteractionBoxRight(TrackAnchor element, OverlayContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getInteractionBoxTop(TrackAnchor element, OverlayContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getInteractionBoxBottom(TrackAnchor element, OverlayContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getRenderBoxLeft(TrackAnchor element, OverlayContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getRenderBoxRight(TrackAnchor element, OverlayContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getRenderBoxTop(TrackAnchor element, OverlayContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getRenderBoxBottom(TrackAnchor element, OverlayContext context, float partialTicks) {
        return 0;
    }

    @Override
    public int getLeftSideLength(TrackAnchor element, Minecraft minecraft) {
        return 0;
    }

    @Override
    public String getMenuName(TrackAnchor element) {
        return "";
    }

    @Override
    public String getFilterName(TrackAnchor element) {
        return "";
    }

    @Override
    public int getMenuTextFillLeftPadding(TrackAnchor element) {
        return 0;
    }

    @Override
    public int getRightClickTitleBackgroundColor(TrackAnchor element) {
        return 0;
    }

    @Override
    public boolean shouldScaleBoxWithOptionalScale() {
        return false;
    }

    @Override
    public boolean isInteractable(xaero.hud.minimap.element.render.MinimapElementRenderLocation location, TrackAnchor element) {
        return false;
    }
}
