package com.minimaptrainoverlay.map;

/**
 * Marker element type for the overlay renderer.
 *
 * <p>The whole overlay is a single element anchored on the minimap centre: Xaero positions it for us
 * (including player rotation and zoom), and we draw the network relative to that origin.</p>
 */
public final class TrackAnchor {
    public static final TrackAnchor INSTANCE = new TrackAnchor();

    private TrackAnchor() {}
}
