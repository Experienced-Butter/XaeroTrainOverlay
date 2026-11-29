package com.minimaptrainoverlay.map;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Per-frame projection state for the minimap overlay.
 *
 * <p>Xaero's Minimap gives every custom element renderer a {@link com.mojang.blaze3d.vertex.PoseStack}
 * that has already been translated to the element's position on screen. We use a single "anchor"
 * element placed on the map centre, so inside {@code renderElement} the pose origin <em>is</em> the
 * minimap centre and all drawing happens in pixels relative to it.</p>
 *
 * <p>The scale/rotation factors below are the exact values Xaero itself uses when it positions
 * elements (see {@code MinimapElementOverMapRendererHandler#translatePosition}), so our projection
 * matches its waypoint and player markers pixel for pixel:</p>
 *
 * <pre>
 *   pixelX = (ps * dx - pc * dz) * zoom
 *   pixelY = (pc * dx + ps * dz) * zoom
 * </pre>
 */
public final class OverlayContext {
    public double anchorX;
    public double anchorZ;
    public double ps = 0.0;
    public double pc = 1.0;
    public double zoom = 1.0;
    public double specW = 64.0;
    public double specH = 64.0;
    /** Half size of the actually visible minimap area (Xaero's specW/specH include the frame). */
    public double halfW = 64.0;
    public double halfH = 64.0;
    /** Size of the render target the minimap is drawn into, used to clip the official raster path. */
    public int framebufferW = 0;
    public int framebufferH = 0;
    public boolean circle;
    public boolean valid;
    public ResourceKey<Level> dimension;

    public double screenX(double worldX, double worldZ) {
        double dx = worldX - anchorX;
        double dz = worldZ - anchorZ;
        return (ps * dx - pc * dz) * zoom;
    }

    public double screenY(double worldX, double worldZ) {
        double dx = worldX - anchorX;
        double dz = worldZ - anchorZ;
        return (pc * dx + ps * dz) * zoom;
    }

    /**
     * Clips a pixel-space segment to the minimap shape.
     *
     * @return {@code null} when nothing is visible, otherwise {@code {x0, y0, x1, y1}}
     */
    public double[] clip(double ax, double ay, double bx, double by) {
        double margin = 0.5;
        if (circle) {
            return clipCircle(ax, ay, bx, by, Math.max(halfW - margin, 1.0));
        }
        return clipRect(ax, ay, bx, by, -halfW + margin, -halfH + margin, halfW - margin, halfH - margin);
    }

    private static double[] clipRect(double ax, double ay, double bx, double by,
                                     double minX, double minY, double maxX, double maxY) {
        double dx = bx - ax;
        double dy = by - ay;
        double t0 = 0.0;
        double t1 = 1.0;

        double[] p = {-dx, dx, -dy, dy};
        double[] q = {ax - minX, maxX - ax, ay - minY, maxY - ay};

        for (int i = 0; i < 4; i++) {
            if (p[i] == 0.0) {
                if (q[i] < 0.0) {
                    return null;
                }
                continue;
            }
            double r = q[i] / p[i];
            if (p[i] < 0.0) {
                if (r > t1) {
                    return null;
                }
                if (r > t0) {
                    t0 = r;
                }
            } else {
                if (r < t0) {
                    return null;
                }
                if (r < t1) {
                    t1 = r;
                }
            }
        }
        if (t0 >= t1) {
            return null;
        }
        return new double[]{ax + t0 * dx, ay + t0 * dy, ax + t1 * dx, ay + t1 * dy};
    }

    private static double[] clipCircle(double ax, double ay, double bx, double by, double radius) {
        double dx = bx - ax;
        double dy = by - ay;
        double a = dx * dx + dy * dy;
        double r2 = radius * radius;

        if (a < 1.0E-9) {
            return (ax * ax + ay * ay) <= r2 ? new double[]{ax, ay, ax, ay} : null;
        }

        double b = 2.0 * (ax * dx + ay * dy);
        double c = ax * ax + ay * ay - r2;
        double disc = b * b - 4.0 * a * c;
        double t0 = 0.0;
        double t1 = 1.0;

        if (disc < 0.0) {
            // No intersection: only visible if the start point is already inside.
            if (c > 0.0) {
                return null;
            }
        } else {
            double root = Math.sqrt(disc);
            double ta = (-b - root) / (2.0 * a);
            double tb = (-b + root) / (2.0 * a);
            t0 = Math.max(t0, Math.min(ta, tb));
            t1 = Math.min(t1, Math.max(ta, tb));
        }

        if (t0 >= t1) {
            return null;
        }
        return new double[]{ax + t0 * dx, ay + t0 * dy, ax + t1 * dx, ay + t1 * dy};
    }
}
