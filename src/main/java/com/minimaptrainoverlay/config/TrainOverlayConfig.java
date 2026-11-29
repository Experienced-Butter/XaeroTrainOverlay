package com.minimaptrainoverlay.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class TrainOverlayConfig {
    /** How the overlay is rendered. */
    public enum RenderMode {
        /** Use Create's own train map renderer whenever the minimap allows it, else the vector fallback. */
        AUTO,
        /** Always use Create's own train map renderer. */
        OFFICIAL,
        /** Always use this mod's vector renderer. */
        VECTOR
    }

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.EnumValue<RenderMode> RENDER_MODE;
    public static final ModConfigSpec.BooleanValue FOLLOW_CREATE_THEME;
    public static final ModConfigSpec.ConfigValue<String> CUSTOM_COLOR;
    public static final ModConfigSpec.IntValue THICKNESS;
    public static final ModConfigSpec.BooleanValue HEIGHT_FADE;
    public static final ModConfigSpec.IntValue OPACITY;
    public static final ModConfigSpec.IntValue SAMPLE_SPACING;
    public static final ModConfigSpec.IntValue MAX_SEGMENTS;
    public static final ModConfigSpec.BooleanValue SHOW_TRAINS;
    public static final ModConfigSpec.DoubleValue TRAIN_MARKER_SCALE;
    public static final ModConfigSpec.BooleanValue CLIP_TO_FRAME;
    public static final ModConfigSpec.BooleanValue OFFICIAL_WITH_SHADERS;
    public static final ModConfigSpec.BooleanValue DEBUG_SYNTHETIC;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Master switch for the railway network overlay drawn on Xaero's Minimap.")
                .translation("minimaptrainoverlay.config.enabled");
        ENABLED = b.define("enabled", true);

        b.comment("AUTO     - use Create's own train map renderer when the minimap is square and",
                        "           locked north, otherwise use this mod's vector renderer.",
                        "OFFICIAL - always use Create's renderer (rotated or circular minimaps will look",
                        "           wrong, because Create's map is a north-up block raster).",
                        "VECTOR   - always use this mod's vector renderer.")
                .translation("minimaptrainoverlay.config.renderMode");
        RENDER_MODE = b.defineEnum("renderMode", RenderMode.AUTO);

        b.comment("Reuse the track colour of Create's own train map theme (Options > Train Map Colour Theme).",
                        "Matches the overlay you see on Xaero's World Map.")
                .translation("minimaptrainoverlay.config.followTheme");
        FOLLOW_CREATE_THEME = b.define("followCreateTheme", true);

        b.comment("Vector renderer: colour used when followCreateTheme is disabled. Hex RGB, no leading '#'.")
                .translation("minimaptrainoverlay.config.color");
        CUSTOM_COLOR = b.define("customColor", "7C57D4");

        b.comment("Vector renderer line width in minimap pixels, range 1-6. 1 matches Create's own 1px tracks.")
                .translation("minimaptrainoverlay.config.thickness");
        THICKNESS = b.defineInRange("thickness", 1, 1, 6);

        b.comment("Vector renderer: fade tracks by height exactly like Create's map does (low tracks", "become faint). The official renderer already fades by height on its own.")
                .translation("minimaptrainoverlay.config.heightFade");
        HEIGHT_FADE = b.define("heightFade", true);

        b.comment("Vector renderer: global opacity multiplier, range 0-255.")
                .translation("minimaptrainoverlay.config.opacity");
        OPACITY = b.defineInRange("opacity", 255, 0, 255);

        b.comment("Resample every N blocks along a track when building the overlay geometry, range 1-32.",
                        "Smaller = smoother curves, more geometry.")
                .translation("minimaptrainoverlay.config.sampleSpacing");
        SAMPLE_SPACING = b.defineInRange("sampleSpacingBlocks", 4, 1, 32);

        b.comment("Hard cap on cached line segments, to stay safe on server-sized networks, range 256-200000.")
                .translation("minimaptrainoverlay.config.maxSegments");
        MAX_SEGMENTS = b.defineInRange("maxSegments", 30000, 256, 200000);

        b.comment("Draw trains too (same sync data Create's world map uses).",
                        "Enabling this makes the client request Create's train map data while in game,",
                        "exactly like opening the world map does.")
                .translation("minimaptrainoverlay.config.showTrains");
        SHOW_TRAINS = b.define("showTrains", true);

        b.comment("Vector renderer: size multiplier for train markers, range 0.3-4.0 (0.75 matches the official look).",
                        "Carriage length comes from the real bogey positions; this scales the marker thickness.")
                .translation("minimaptrainoverlay.config.trainMarkerScale");
        TRAIN_MARKER_SCALE = b.defineInRange("trainMarkerScale", 0.75D, 0.3D, 4.0D);

        b.comment("Clip the official renderer to the minimap frame.",
                        "Xaero draws the minimap into a render target slightly larger than the visible",
                        "frame, so the raster can bleed a few pixels over the border. The scissor used for",
                        "this is expressed in the render target's pixel space; on setups where that space",
                        "does not match (e.g. a null render target is reported), leaving this off is safer.")
                .translation("minimaptrainoverlay.config.clipToFrame");
        CLIP_TO_FRAME = b.define("clipOfficialToFrame", true);

        b.comment("Allow AUTO to use Create's renderer while a shader mod (Iris/Oculus) is loaded.",
                        "Create's raster blit mixes its own render type into Xaero's minimap pass, which is",
                        "known to upset shader packs; with this off, AUTO stays on the vector renderer when",
                        "Iris is present. OFFICIAL mode ignores this setting and always uses Create's renderer.")
                .translation("minimaptrainoverlay.config.officialWithShaders");
        OFFICIAL_WITH_SHADERS = b.define("officialWithShaders", false);


        b.comment("Debug: draw a synthetic test network instead of reading Create's track graph.",
                        "Useful to check the overlay even when the world has no rails yet.")
                .translation("minimaptrainoverlay.config.debugSynthetic");
        DEBUG_SYNTHETIC = b.define("debugSyntheticNetwork", false);

        SPEC = b.build();
    }

    private TrainOverlayConfig() {}

    public static boolean enabled() {
        return ENABLED.get();
    }

    public static RenderMode renderMode() {
        return RENDER_MODE.get();
    }

    public static double sampleSpacing() {
        return SAMPLE_SPACING.get();
    }

    public static int maxSegments() {
        return MAX_SEGMENTS.get();
    }

    public static double trainMarkerScale() {
        return TRAIN_MARKER_SCALE.get();
    }
}
