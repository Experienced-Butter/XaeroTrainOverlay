package com.xaerotrainoverlay.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class TrainOverlayConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.BooleanValue FOLLOW_CREATE_THEME;
    public static final ModConfigSpec.ConfigValue<String> CUSTOM_COLOR;
    public static final ModConfigSpec.IntValue THICKNESS;
    public static final ModConfigSpec.BooleanValue HEIGHT_FADE;
    public static final ModConfigSpec.IntValue OPACITY;
    public static final ModConfigSpec.IntValue SAMPLE_SPACING;
    public static final ModConfigSpec.IntValue MAX_SEGMENTS;
    public static final ModConfigSpec.BooleanValue SHOW_TRAINS;
    public static final ModConfigSpec.DoubleValue TRAIN_MARKER_SCALE;
    public static final ModConfigSpec.BooleanValue DEBUG_SYNTHETIC;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Master switch for the railway network overlay drawn on Xaero's Minimap.")
                .translation("xaerotrainoverlay.config.enabled");
        ENABLED = b.define("enabled", true);

        b.comment("Reuse the track colour of Create's own train map theme (Options > Train Map Colour Theme).",
                        "Matches the overlay you see on Xaero's World Map.")
                .translation("xaerotrainoverlay.config.followTheme");
        FOLLOW_CREATE_THEME = b.define("followCreateTheme", true);

        b.comment("Colour used when followCreateTheme is disabled. Hex RGB, no leading '#'.")
                .translation("xaerotrainoverlay.config.color");
        CUSTOM_COLOR = b.define("customColor", "7C57D4");

        b.comment("Line width in minimap pixels (before GUI scale).")
                .translation("xaerotrainoverlay.config.thickness");
        THICKNESS = b.defineInRange("thickness", 2, 1, 6);

        b.comment("Fade tracks by height exactly like Create's map does (low tracks become faint).")
                .translation("xaerotrainoverlay.config.heightFade");
        HEIGHT_FADE = b.define("heightFade", true);

        b.comment("Global opacity multiplier, 0-255.")
                .translation("xaerotrainoverlay.config.opacity");
        OPACITY = b.defineInRange("opacity", 255, 0, 255);

        b.comment("Resample every N blocks along a track when building the overlay geometry.",
                        "Smaller = smoother curves, more geometry.")
                .translation("xaerotrainoverlay.config.sampleSpacing");
        SAMPLE_SPACING = b.defineInRange("sampleSpacingBlocks", 4, 1, 32);

        b.comment("Hard cap on cached line segments, to stay safe on server-sized networks.")
                .translation("xaerotrainoverlay.config.maxSegments");
        MAX_SEGMENTS = b.defineInRange("maxSegments", 30000, 256, 200000);

        b.comment("Draw trains on the minimap too (same sync data Create's world map uses).",
                        "Enabling this makes the client request Create's train map data while in game,",
                        "exactly like opening the world map does.")
                .translation("xaerotrainoverlay.config.showTrains");
        SHOW_TRAINS = b.define("showTrains", true);

        b.comment("Size multiplier for the train markers drawn on the minimap (1.0 = default).",
                        "Carriage length comes from the real bogey positions; this scales the marker thickness.")
                .translation("xaerotrainoverlay.config.trainMarkerScale");
        TRAIN_MARKER_SCALE = b.defineInRange("trainMarkerScale", 1.0D, 0.3D, 4.0D);

        b.comment("Debug: draw a synthetic test network instead of reading Create's track graph.",
                        "Useful to check the overlay even when the world has no rails yet.")
                .translation("xaerotrainoverlay.config.debugSynthetic");
        DEBUG_SYNTHETIC = b.define("debugSyntheticNetwork", false);

        SPEC = b.build();
    }

    private TrainOverlayConfig() {}

    public static boolean enabled() {
        return ENABLED.get();
    }

    public static double sampleSpacing() {
        return SAMPLE_SPACING.get();
    }

    public static double trainMarkerScale() {
        return TRAIN_MARKER_SCALE.get();
    }

    public static int maxSegments() {
        return MAX_SEGMENTS.get();
    }
}
