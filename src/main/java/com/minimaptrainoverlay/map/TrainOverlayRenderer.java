package com.minimaptrainoverlay.map;

import java.util.List;

import org.joml.Matrix4f;
import org.joml.Quaternionf;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.simibubi.create.compat.trainmap.TrainMapManager;
import com.simibubi.create.compat.trainmap.TrainMapRenderer;
import com.minimaptrainoverlay.config.TrainOverlayConfig;
import com.minimaptrainoverlay.config.TrainOverlayConfig.RenderMode;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Rect2i;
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
 * <p>Two renderers exist, selected by {@code renderMode}:</p>
 * <ul>
 *   <li><b>OFFICIAL</b> — Create's own {@code TrainMapManager.renderAndPick(...)}: the same 1 px per
 *       block raster the world map shows, including Create's station sprites and train sprites. It is
 *       a north-up block map, so it only lines up when the minimap is square and locked north. Mouse
 *       picking is disabled by passing coordinates far outside the map.</li>
 *   <li><b>VECTOR</b> — this mod's own segment renderer, which works with any rotation, zoom and
 *       circular minimaps. Its look copies Create's: 1 px tracks, black outline, darker shade on one
 *       side, and shaded carriage boxes for trains.</li>
 * </ul>
 *
 * <p>{@code AUTO} picks OFFICIAL when the minimap is square and north-up, VECTOR otherwise.</p>
 */
public final class TrainOverlayRenderer extends MinimapElementRenderer<TrackAnchor, OverlayContext> {
    private static final int DEFAULT_RGB = 0x7C57D4;
    private static final int DEFAULT_DARK_RGB = 0x70437D;

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("minimaptrainoverlay");

    private static final RenderType OVERLAY = RenderType.create(
            "minimaptrainoverlay_tracks",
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
    private boolean warnedOfficial;
    private static RenderMode lastLoggedMode;
    private static boolean loggedScissor;

    public TrainOverlayRenderer(Object handler) {
        super(new TrackAnchorReader(), new TrackAnchorProvider(), new OverlayContext());
        this.transform = new MinimapTransformAccess(handler);
    }

    @Override
    public int getOrder() {
        // Draw under Xaero's own markers (waypoints = 100, entity radar = default) so they stay on top.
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
        if (renderInfo.framebuffer != null) {
            context.framebufferW = renderInfo.framebuffer.width;
            context.framebufferH = renderInfo.framebuffer.height;
        }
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

        RenderMode mode = TrainOverlayConfig.renderMode();
        if (mode == RenderMode.AUTO) {
            mode = isSquareAndNorthUp(context) ? RenderMode.OFFICIAL : RenderMode.VECTOR;
        }

        float uiScale = optionalScale > 0.0F ? optionalScale : 1.0F;

        if (mode != lastLoggedMode) {
            lastLoggedMode = mode;
            LOGGER.info("render mode: {} (square={}, northUp={}, ps={}, pc={}, zoom={})",
                    mode, !context.circle, isSquareAndNorthUp(context), context.ps, context.pc, context.zoom);
        }

        if (mode == RenderMode.OFFICIAL) {
            if (renderOfficial(context, guiGraphics)) {
                return true;
            }
            if (TrainOverlayConfig.renderMode() == RenderMode.OFFICIAL) {
                // Forced official mode: nothing else to draw.
                return false;
            }
            // AUTO: fall through to the vector renderer.
        }

        renderVector(context, guiGraphics, vanillaBufferSource, uiScale);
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

    // ------------------------------------------------------------------ official (Create raster)

    /** Create's own map is a north-up, 1 px per block raster, so it can only be reused as-is then. */
    private static boolean isSquareAndNorthUp(OverlayContext context) {
        // Xaero's north-up orientation is ps = +-1, pc = 0 (it maps world +x to screen +x).
        return !context.circle && Math.abs(context.pc) < 1.0E-3 && Math.abs(context.ps) > 0.99;
    }

    private boolean renderOfficial(OverlayContext context, GuiGraphics graphics) {
        double zoom = context.zoom;
        if (zoom <= 0.0) {
            return false;
        }
        double halfWidthBlocks = context.halfW / zoom;
        double halfHeightBlocks = context.halfH / zoom;
        Rect2i bounds = new Rect2i(
                Mth.floor(context.anchorX - halfWidthBlocks),
                Mth.floor(context.anchorZ - halfHeightBlocks),
                Math.max(1, (int) Math.ceil(halfWidthBlocks * 2.0)),
                Math.max(1, (int) Math.ceil(halfHeightBlocks * 2.0)));

        // The map pose maps world (dx, dz) to (ps*dx - pc*dz, pc*dx + ps*dz), which is a rotation by
        // atan2(pc, ps). Applying exactly that to Create's north-up raster makes it land where the
        // vector renderer would have put the same track.
        float rotation = (float) Math.atan2(context.pc, context.ps);

        PoseStack pose = graphics.pose();

        // Create's pass flushes the shared GUI buffer, so whatever state is live right now is what the
        // flush will use. Snapshot it and put it back afterwards: Xaero draws its own elements right
        // after us, through its own shaders, and shader pipelines (Iris) are sensitive to leaked state.
        boolean hadDepth = RenderSystem.isOnRenderThread() && glFlag(org.lwjgl.opengl.GL11.GL_DEPTH_TEST);
        boolean hadBlend = glFlag(org.lwjgl.opengl.GL11.GL_BLEND);
        float[] shaderColor = RenderSystem.getShaderColor();

        try {
            // Xaero's minimap blits are shader-based and read the model-view matrix when the batch is
            // flushed. Flush them first, while their own matrix is still on the stack, so they are not
            // re-rendered through the transform below.
            safeFlush(graphics);
        } catch (Throwable ignored) {
            // Older/newer GuiGraphics without flush(): fall through and hope for the best.
        }

        // Optional: clip to the visible minimap square.
        boolean scissored = TrainOverlayConfig.CLIP_TO_FRAME.get() && enableMinimapScissor(graphics, context);

        pose.pushPose();
        try {
            pose.scale((float) zoom, (float) zoom, 1.0F);
            pose.mulPose(new Quaternionf().rotateZ(rotation));
            pose.translate((float) -context.anchorX, (float) -context.anchorZ, 0.0F);
            // Create's full train map pass: track raster, station sprites and train sprites. Mouse
            // coordinates are far outside everything, so its hover/pick logic never fires - this is
            // "Create's renderer without the mouse interaction a minimap cannot use".
            TrainMapManager.renderAndPick(graphics, Integer.MIN_VALUE / 4, Integer.MIN_VALUE / 4, false, bounds);
            // It flushes the shared buffer internally; make sure anything left is flushed under our
            // matrix too, before the pose is popped.
            safeFlush(graphics);
            return true;
        } catch (Throwable t) {
            if (!warnedOfficial) {
                warnedOfficial = true;
                LOGGER.warn("Create's train map renderer failed on the minimap, falling back to vectors", t);
            }
            return false;
        } finally {
            pose.popPose();
            if (scissored) {
                disableScissorQuietly(graphics);
            }
            restoreRenderState(hadDepth, hadBlend, shaderColor);
        }
    }

    /** {@code GuiGraphics.flush()} that never lets a shader-pipeline exception escape into Xaero. */
    private static void safeFlush(GuiGraphics graphics) {
        try {
            graphics.flush();
        } catch (Throwable t) {
            LOGGER.debug("flush() during the official train-map pass failed", t);
        }
    }

    private static void disableScissorQuietly(GuiGraphics graphics) {
        try {
            graphics.disableScissor();
        } catch (Throwable ignored) {
            // Nothing sensible to do; the next frame re-enables it as needed.
        }
    }

    private static boolean glFlag(int cap) {
        try {
            return org.lwjgl.opengl.GL11.glIsEnabled(cap);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Puts depth test, blend and shader colour back the way Xaero expects them. */
    private static void restoreRenderState(boolean depth, boolean blend, float[] color) {
        try {
            if (color != null && color.length >= 4) {
                RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
            }
        } catch (Throwable ignored) {
            // Best effort only.
        }
        try {
            if (blend) {
                RenderSystem.enableBlend();
            } else {
                RenderSystem.disableBlend();
            }
        } catch (Throwable ignored) {
            // Best effort only.
        }
        try {
            if (depth) {
                RenderSystem.enableDepthTest();
            } else {
                RenderSystem.disableDepthTest();
            }
        } catch (Throwable ignored) {
            // Best effort only.
        }
    }

    /**
     * Clips drawing to the visible minimap square.
     *
     * <p>Xaero renders the minimap slightly larger than the visible frame (its {@code specW/specH}
     * are the render-target half size, {@code halfViewW/halfViewH} the visible half size), so Create's
     * raster has to be scissored or it bleeds a few pixels over the frame. The scissor is expressed in
     * the render target's pixel space; the box is symmetric about the centre, so the bottom-left
     * origin of the scissor box does not matter.</p>
     */
    private static boolean enableMinimapScissor(GuiGraphics graphics, OverlayContext context) {
        try {
            Matrix4f matrix = graphics.pose().last().pose();
            float cx = matrix.m30();
            float cy = matrix.m31();
            float scaleX = (float) Math.sqrt(matrix.m00() * matrix.m00() + matrix.m10() * matrix.m10());
            int halfW = (int) Math.round(context.halfW);
            int halfH = (int) Math.round(context.halfH);
            if (!loggedScissor) {
                loggedScissor = true;
                net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                LOGGER.info("overlay clip probe: poseTranslate={},{} poseScale={} half={}x{} spec={}x{} fb={}x{} window={}x{} guiScale={}",
                        cx, cy, scaleX, halfW, halfH, context.specW, context.specH,
                        context.framebufferW, context.framebufferH,
                        mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.getWindow().getGuiScale());
            }
            // Shrink by the pose scale so the box matches the visible pixels, then convert to GUI space.
            int guiHalfW = Math.round(halfW * scaleX);
            int guiHalfH = Math.round(halfH * scaleX);
            int gx = Math.round(cx);
            int gy = Math.round(cy);
            graphics.enableScissor(gx - guiHalfW, gy - guiHalfH, gx + guiHalfW, gy + guiHalfH);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }


    // ------------------------------------------------------------------ vector fallback

    private void renderVector(OverlayContext context, GuiGraphics graphics,
                              MultiBufferSource.BufferSource vanillaBufferSource, float uiScale) {
        List<TrackData.Segment> segments = TrackData.forDimension(context.dimension);
        List<TrackData.TrainMarker> trains = TrainOverlayConfig.SHOW_TRAINS.get()
                ? TrackData.trainsFor(context.dimension)
                : List.of();
        if (segments.isEmpty() && trains.isEmpty()) {
            return;
        }

        Matrix4f matrix = graphics.pose().last().pose();
        VertexConsumer consumer = vanillaBufferSource.getBuffer(OVERLAY);

        double halfWidth = Math.max(0.5, TrainOverlayConfig.THICKNESS.get() * uiScale * 0.5);
        double outlineWidth = halfWidth + Math.max(0.4, 0.4 * uiScale);
        double shadeOffset = Math.max(0.5, 0.5 * uiScale);
        double limit = Math.max(context.halfW, context.halfH) + 16.0;

        int rgb = baseRgb();
        int darkRgb = darkRgb();
        int opacity = TrainOverlayConfig.OPACITY.get();

        for (TrackData.Segment segment : segments) {
            double ax = context.screenX(segment.x1(), segment.z1());
            double ay = context.screenY(segment.x1(), segment.z1());
            double bx = context.screenX(segment.x2(), segment.z2());
            double by = context.screenY(segment.x2(), segment.z2());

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

            // Same layering as Create's raster: dark outline, darker shade along one side, main colour.
            int outlineAlpha = Math.min(255, alpha / 2);
            quad(consumer, matrix, offset(clipped, shadeOffset, shadeOffset), outlineWidth + 0.3, outlineAlpha << 24);
            quad(consumer, matrix, offset(clipped, shadeOffset, shadeOffset), halfWidth, (alpha << 24) | darkRgb);
            quad(consumer, matrix, clipped, halfWidth, (alpha << 24) | rgb);
        }

        if (!trains.isEmpty()) {
            double markerHalf = Math.max(1.6 * TrainOverlayConfig.trainMarkerScale() * uiScale, 1.5 * uiScale);
            for (TrackData.TrainMarker marker : trains) {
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
                // Stretch the capsule by its own half width so short carriages still read as a box.
                double ux = dx / len * markerHalf;
                double uy = dy / len * markerHalf;
                double[] carriage = context.clip(ax - ux, ay - uy, bx + ux, by + uy);
                if (carriage == null) {
                    continue;
                }

                // Shaded box: shadow, outline, body, bright front face. The colour is the train's own
                // "Color on Maps" value from the station screen, i.e. the colour Create uses for it too.
                int markerRgb = marker.rgb();
                quad(consumer, matrix, offset(carriage, markerHalf * 0.9, markerHalf * 0.9),
                        markerHalf, 0xB0181820);
                quad(consumer, matrix, carriage, markerHalf + 0.5 * uiScale, 0xFF0E0E12);
                quad(consumer, matrix, carriage, markerHalf, 0xFF000000 | markerRgb);
                double fx = ax + (bx - ax) * 0.55;
                double fy = ay + (by - ay) * 0.55;
                double[] front = context.clip(fx, fy, bx + ux, by + uy);
                if (front != null) {
                    quad(consumer, matrix, front, Math.max(0.5, markerHalf * 0.72),
                            0xFF000000 | tint(markerRgb, 0.55));
                }
            }
        }
    }

    private static double[] offset(double[] segment, double dx, double dy) {
        return new double[]{segment[0] + dx, segment[1] + dy, segment[2] + dx, segment[3] + dy};
    }

    /** Blends a colour towards white, for the carriage body/front tints. */
    private static int tint(int rgb, double amount) {
        int r = (int) Math.round((rgb >> 16 & 0xFF) + (255 - (rgb >> 16 & 0xFF)) * amount);
        int g = (int) Math.round((rgb >> 8 & 0xFF) + (255 - (rgb >> 8 & 0xFF)) * amount);
        int b = (int) Math.round((rgb & 0xFF) + (255 - (rgb & 0xFF)) * amount);
        return (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF);
    }

    // ------------------------------------------------------------------ colours

    private static Object themeOption;
    private static java.lang.reflect.Method themeGetter;
    private static boolean themeUnavailable;

    /**
     * Colour of the network, following Create's own train map theme by default.
     *
     * <p>Create's config option is read reflectively: its config classes extend Catnip's
     * {@code ConfigBase}, and Catnip is shaded inside Ponder, so it is never on the compile
     * classpath. The values are the exact palette {@code TrainMapManager#redrawAll} uses.</p>
     */
    private static String themeName() {
        if (themeUnavailable) {
            return null;
        }
        try {
            if (themeOption == null) {
                Class<?> allConfigs = Class.forName("com.simibubi.create.infrastructure.config.AllConfigs");
                Object client = allConfigs.getMethod("client").invoke(null);
                themeOption = client.getClass().getField("trainMapColorTheme").get(client);
                themeGetter = themeOption.getClass().getMethod("get");
            }
            Object theme = themeGetter.invoke(themeOption);
            return theme instanceof Enum<?> value ? value.name() : null;
        } catch (Throwable t) {
            themeUnavailable = true;
            return null;
        }
    }

    private static int baseRgb() {
        if (TrainOverlayConfig.FOLLOW_CREATE_THEME.get()) {
            String theme = themeName();
            if ("GREY".equals(theme)) {
                return 0xA8B5B5;
            }
            if ("WHITE".equals(theme)) {
                return 0xE8F9F9;
            }
            return DEFAULT_RGB;
        }
        return parseColor(TrainOverlayConfig.CUSTOM_COLOR.get(), DEFAULT_RGB);
    }

    private static int darkRgb() {
        if (TrainOverlayConfig.FOLLOW_CREATE_THEME.get()) {
            String theme = themeName();
            if ("GREY".equals(theme)) {
                return 0x776E6C;
            }
            if ("WHITE".equals(theme)) {
                return 0x889595;
            }
            return DEFAULT_DARK_RGB;
        }
        int rgb = parseColor(TrainOverlayConfig.CUSTOM_COLOR.get(), DEFAULT_RGB);
        // Same relationship Create's palette has between main and darker colour: 75% brightness.
        int r = (rgb >> 16 & 0xFF) * 3 / 4;
        int g = (rgb >> 8 & 0xFF) * 3 / 4;
        int b = (rgb & 0xFF) * 3 / 4;
        return r << 16 | g << 8 | b;
    }

    private static int parseColor(String raw, int fallback) {
        try {
            String value = raw.trim();
            if (value.startsWith("#")) {
                value = value.substring(1);
            }
            if (value.length() == 6) {
                return Integer.parseInt(value, 16) & 0xFFFFFF;
            }
        } catch (Throwable ignored) {
            // Malformed value: keep the default.
        }
        return fallback;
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

    // ------------------------------------------------------------------ quad helpers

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
