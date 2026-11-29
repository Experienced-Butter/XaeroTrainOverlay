package com.minimaptrainoverlay.map;

import java.lang.reflect.Field;

/**
 * Reads the projection parameters Xaero stores privately on its over-map element handler
 * ({@code xaero.hud.minimap.element.render.over.MinimapElementOverMapRendererHandler}).
 *
 * <p>They are refreshed by {@code prepareRender(...)} on every frame, right before our renderer runs,
 * so reading them here always yields the values used for the current frame. Kept isolated so a
 * failure only degrades to "overlay off" instead of crashing the HUD.</p>
 */
final class MinimapTransformAccess {
    private final Object handler;
    private Field ps;
    private Field pc;
    private Field zoom;
    private Field specW;
    private Field specH;
    private Field halfViewW;
    private Field halfViewH;
    private Field circle;

    private boolean resolved;

    MinimapTransformAccess(Object handler) {
        this.handler = handler;
    }

    private boolean resolve() {
        if (resolved) {
            return ps != null;
        }
        resolved = true;
        try {
            Class<?> type = handler.getClass();
            ps = field(type, "ps");
            pc = field(type, "pc");
            zoom = field(type, "zoom");
            specW = field(type, "specW");
            specH = field(type, "specH");
            halfViewW = field(type, "halfViewW");
            halfViewH = field(type, "halfViewH");
            circle = field(type, "circle");
        } catch (Throwable ignored) {
            ps = null;
        }
        return ps != null;
    }

    private static Field field(Class<?> type, String name) {
        // The handler Xaero hands out is the legacy xaero.common... subclass; ps/pc/zoom/specW/... are
        // declared on its xaero.hud... parent, so the whole hierarchy has to be searched.
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
                // keep walking up
            } catch (Throwable t) {
                throw new IllegalStateException("cannot access field " + name, t);
            }
        }
        throw new IllegalStateException("missing field " + name);
    }

    /** @return true when the context could be filled in for this frame */
    boolean read(OverlayContext ctx) {
        if (!resolve()) {
            return false;
        }
        try {
            ctx.ps = ps.getDouble(handler);
            ctx.pc = pc.getDouble(handler);
            ctx.zoom = zoom.getDouble(handler);
            ctx.specW = specW.getDouble(handler);
            ctx.specH = specH.getDouble(handler);
            double hw = halfViewW.getInt(handler);
            double hh = halfViewH.getInt(handler);
            if (hw > 0.0 && hh > 0.0) {
                ctx.halfW = hw;
                ctx.halfH = hh;
            } else {
                ctx.halfW = ctx.specW;
                ctx.halfH = ctx.specH;
            }
            ctx.circle = circle.getBoolean(handler);
            return ctx.zoom > 0.0;
        } catch (Throwable t) {
            return false;
        }
    }
}
