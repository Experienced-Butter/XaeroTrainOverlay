package com.xaerotrainoverlay.map;

import java.util.List;

import org.joml.Matrix4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.xaerotrainoverlay.config.TrainOverlayConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

import xaero.common.graphics.renderer.multitexture.MultiTextureRenderTypeRendererProvider;
import xaero.hud.minimap.element.render.MinimapElementRenderInfo;
import xaero.hud.minimap.element.render.MinimapElementRenderLocation;
import xaero.hud.minimap.element.render.MinimapElementRenderer;

/**
 * Draws Create's railway network on top of Xaero's Minimap.
 *
 * <p>Registered through Xaero's public element API (no mixins): Xaero calls {@link #preRender} once
 * per frame, then {@link #renderElement} for our single anchor element, then {@link #postRender}.</p>
 */
public final class TrainOverlayRenderer extends MinimapElementRenderer<TrackAnchor, OverlayContext> {
    private static final int DEFAULT_RGB = 0x7C57D4;

    private static final RenderType OVERLAY = RenderType.create(
            "xaerotrainoverlay_tracks",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            262144,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorShader))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setCullState(RenderStateShard.NO_CULL)
                    .createCompositeState(false));

    private final MinimapTransformAccess transform;
    private boolean warnedTransform;
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("xaerotrainoverlay");

    public TrainOverlayRenderer(Object handler) {
        super(new TrackAnchorReader(), new TrackAnchorProvider(), new OverlayContext());
        this.transform = new MinimapTransformAccess(handler);
    }

    @Override
    public int getOrder() {
        // Draw under Xaero's own markers (waypoints, player tracker) so they stay readable on top.
        return -100;
    }

    @Override
    public boolean shouldRender(MinimapElementRenderLocation location) {
        return location == MinimapElementRenderLocation.OVER_MINIMAP;
    }

    @Override
    public void preRender(MinimapElementRenderInfo renderInfo,
                          MultiBufferSource.BufferSource vanillaBufferSource,
                          MultiTextureRenderTypeRendererProvider multiTextureRenderTypeRenderers) {
        OverlayContext context = getContext();
        context.valid = false;
        context.anchorX = renderInfo.renderPos.x;
        context.anchorZ = renderInfo.renderPos.z;
        context.dimension = renderInfo.mapDimension;
        if (!TrainOverlayConfig.enabled()) {
            return;
        }
        if (!transform.read(context)) {
            if (!warnedTransform) {
                warnedTransform = true;
                LOGGER.warn("Xaero's minimap transform could not be read; railway overlay stays off");
            }
            return;
        }
        context.valid = true;
        RenderSystem.disableDepthTest();
    }

    @Override
    public boolean renderElement(TrackAnchor element, boolean highlighted, boolean outOfBounds,
                                 double optionalDepth, float optionalScale, double partialX, double partialY,
                                 MinimapElementRenderInfo renderInfo, GuiGraphics guiGraphics,
                                 MultiBufferSource.BufferSource vanillaBufferSource) {
        OverlayContext context = getContext();
        if (!context.valid) {
            return false;
        }

        List<TrackData.Segment> segments = TrackData.forDimension(context.dimension);
        if (segments.isEmpty()) {
            return false;
        }

        PoseStack pose = guiGraphics.pose();
        Matrix4f matrix = pose.last().pose();
        VertexConsumer consumer = vanillaBufferSource.getBuffer(OVERLAY);

        float uiScale = optionalScale > 0.0F ? optionalScale : 1.0F;
        double halfWidth = Math.max(0.5, TrainOverlayConfig.THICKNESS.get() * uiScale * 0.5);
        double outlineWidth = halfWidth + Math.max(0.5, 0.5 * uiScale);
        double limit = Math.max(context.halfW, context.halfH) + 16.0;

        int rgb = baseRgb();
        int opacity = TrainOverlayConfig.OPACITY.get();

        for (TrackData.Segment segment : segments) {
            double ax = context.screenX(segment.x1(), segment.z1());
            double ay = context.screenY(segment.x1(), segment.z1());
            double bx = context.screenX(segment.x2(), segment.z2());
            double by = context.screenY(segment.x2(), segment.z2());

            // Cheap rejection before the exact clip.
            if ((ax < -limit && bx < -limit) || (ax > limit && bx > limit)
                    || (ay < -limit && by < -limit) || (ay > limit && by > limit)) {
                continue;
            }

            double[] clipped = context.clip(ax, ay, bx, by);
            if (clipped == null) {
                continue;
            }

            int alpha = alphaFor(segment.midY(), opacity);
            if (alpha <= 2) {
                continue;
            }

            // Faint black outline first, then the track colour on top: same layering Create uses on
            // its own train map, so rails stay visible against bright terrain.
            int outlineAlpha = Math.min(255, alpha / 2);
            quad(consumer, matrix, clipped, outlineWidth, outlineAlpha << 24);
            quad(consumer, matrix, clipped, halfWidth, (alpha << 24) | rgb);
        }

        // Trains are drawn after the network, so they sit on top of the lines they run on,
        // while Xaero's own entity icons (drawn by its radar renderer, which has a higher order)
        // still end up on top of everything here.
        if (TrainOverlayConfig.SHOW_TRAINS.get()) {
            double markerHalf = 2.0 * TrainOverlayConfig.trainMarkerScale() * uiScale;
            double markerOutline = markerHalf + Math.max(0.5, 0.5 * uiScale);
            for (TrackData.TrainMarker marker : TrackData.trainsFor(context.dimension)) {
                double ax = context.screenX(marker.x1(), marker.z1());
                double ay = context.screenY(marker.x1(), marker.z1());
                double bx = context.screenX(marker.x2(), marker.z2());
                double by = context.screenY(marker.x2(), marker.z2());
                if ((ax < -limit && bx < -limit) || (ax > limit && bx > limit)
                        || (ay < -limit && by < -limit) || (ay > limit && by > limit)) {
                    continue;
                }
                double dx = bx - ax;
                double dy = by - ay;
                double len = Math.sqrt(dx * dx + dy * dy);
                if (len < 1.0E-4) {
                    continue;
                }
                // Stretch the capsule by its own half width so short carriages still read as a block.
                double ux = dx / len * markerHalf;
                double uy = dy / len * markerHalf;
                double[] clipped = context.clip(ax - ux, ay - uy, bx + ux, by + uy);
                if (clipped == null) {
                    continue;
                }
                quad(consumer, matrix, clipped, markerOutline, 0xFF000000);
                quad(consumer, matrix, clipped, markerHalf, 0xFFFFEFEF);
            }
        }

        return true;
    }

    @Override
    public void postRender(MinimapElementRenderInfo renderInfo,
                           MultiBufferSource.BufferSource vanillaBufferSource,
                           MultiTextureRenderTypeRendererProvider multiTextureRenderTypeRenderers) {
        if (vanillaBufferSource != null) {
            vanillaBufferSource.endBatch(OVERLAY);
        }
    }

    /**
     * Colour of the network, following Create's own train map theme by default.
     *
     * <p>Create's config option is read reflectively: its config classes extend Catnip's
     * {@code ConfigBase}, and Catnip is shipped inside Create as a nested jar, so it is not part of
     * the compile classpath. The values themselves are the exact palette
     * {@code TrainMapManager#redrawAll} uses for the world map.</p>
     */
    private static Object themeOption;
    private static java.lang.reflect.Method themeGetter;
    private static boolean themeUnavailable;

    private static int baseRgb() {
        if (TrainOverlayConfig.FOLLOW_CREATE_THEME.get()) {
            if (!themeUnavailable) {
                try {
                    if (themeOption == null) {
                        Class<?> allConfigs = Class.forName("com.simibubi.create.infrastructure.config.AllConfigs");
                        Object client = allConfigs.getMethod("client").invoke(null);
                        themeOption = client.getClass().getField("trainMapColorTheme").get(client);
                        themeGetter = themeOption.getClass().getMethod("get");
                    }
                    Object theme = themeGetter.invoke(themeOption);
                    if (theme instanceof Enum<?> value) {
                        return switch (value.name()) {
                            case "GREY" -> 0xA8B5B5;
                            case "WHITE" -> 0xE8F9F9;
                            default -> DEFAULT_RGB;
                        };
                    }
                } catch (Throwable t) {
                    // Create config not ready yet, or moved: keep the default palette from now on.
                    themeUnavailable = true;
                }
            }
            return DEFAULT_RGB;
        }
        try {
            String raw = TrainOverlayConfig.CUSTOM_COLOR.get().trim();
            if (raw.startsWith("#")) {
                raw = raw.substring(1);
            }
            if (raw.length() == 6) {
                return Integer.parseInt(raw, 16) & 0xFFFFFF;
            }
        } catch (Throwable ignored) {
            // Malformed value: keep the default.
        }
        return DEFAULT_RGB;
    }

    /**
     * Height based fade, copied from Create's {@code TrainMapManager#mapYtoAlpha} so the minimap
     * overlay and the world map overlay look the same at the same altitude.
     */
    private static int alphaFor(double y, int opacityMultiplier) {
        int alpha = 255;
        if (TrainOverlayConfig.HEIGHT_FADE.get()) {
            Level level = Minecraft.getInstance().level;
            int minY = level != null ? level.getMinBuildHeight() : -64;
            alpha = Mth.clamp(32 + Mth.floor((y - minY) / 4.0), 0, 255);
        }
        return Mth.clamp(alpha * opacityMultiplier / 255, 0, 255);
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix, double[] clipped,
                             double halfWidth, int argb) {
        double x0 = clipped[0];
        double y0 = clipped[1];
        double x1 = clipped[2];
        double y1 = clipped[3];

        double dx = x1 - x0;
        double dy = y1 - y0;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length < 1.0E-6) {
            return;
        }
        double nx = -dy / length * halfWidth;
        double ny = dx / length * halfWidth;

        int a = (argb >>> 24) & 0xFF;
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;

        vertex(consumer, matrix, x0 + nx, y0 + ny, r, g, b, a);
        vertex(consumer, matrix, x0 - nx, y0 - ny, r, g, b, a);
        vertex(consumer, matrix, x1 - nx, y1 - ny, r, g, b, a);
        vertex(consumer, matrix, x1 + nx, y1 + ny, r, g, b, a);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix,
                               double x, double y, int r, int g, int b, int a) {
        consumer.addVertex(matrix, (float) x, (float) y, 0.0F).setColor(r, g, b, a);
    }
}
