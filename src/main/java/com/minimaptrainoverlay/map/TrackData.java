package com.minimaptrainoverlay.map;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.simibubi.create.CreateClient;
import com.simibubi.create.compat.trainmap.TrainMapManager;
import com.simibubi.create.compat.trainmap.TrainMapRenderer;
import com.simibubi.create.compat.trainmap.TrainMapSync;
import com.simibubi.create.compat.trainmap.TrainMapSyncClient;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.minimaptrainoverlay.config.TrainOverlayConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side snapshot of Create's synced railway network, flattened into drawable line segments.
 *
 * <p>The data comes from {@code CreateClient.RAILWAYS.trackNetworks}, which is the exact same source
 * Create itself paints on Xaero's World Map, so the minimap overlay and the world map overlay always
 * agree with each other.</p>
 */
public final class TrackData {
    /** One straight piece of track in world space. */
    public record Segment(double x1, double z1, double y1, double x2, double z2, double y2) {
        public double midY() {
            return (y1 + y2) * 0.5;
        }
    }

    /** One carriage of a train, as a line between its two bogeys (world space). */
    public record TrainMarker(double x1, double z1, double x2, double z2, int rgb) {}

    private static final List<Segment> EMPTY = Collections.emptyList();

    private static ResourceKey<Level> cachedDim;
    private static int cachedVersion = -1;
    private static int cachedNetworks = -1;
    private static double cachedSpacing = -1;
    private static boolean cachedDebug;
    private static List<Segment> cache = EMPTY;
    private static List<TrainMarker> trainCache = List.of();
    private static boolean requestingTrains;
    private static int ticksSinceRebuild = 1000;
    private static int emptyRetries;
    private static boolean repairedRaster;
    private static final java.util.Map<java.util.UUID, Integer> lastTrainColors = new java.util.HashMap<>();

    /**
     * Body colours of Create's 16 train map colours, sampled from its own
     * {@code trainmap_sprite_sheet.png} (4x4 cells, row = index / 4, col = index % 4).
     */
    private static final int[] TRAIN_COLOURS = {
            0x696A6A, 0x8E6348, 0x4C9A46, 0x405C9A,
            0x303036, 0x97373F, 0x1D6634, 0x8D47A1,
            0x4A555A, 0xD88B4C, 0x279396, 0xBD639F,
            0x8A8A83, 0xD9A458, 0x4FA5B5, 0xD18597
    };
    private static int buildLogs;

    private TrackData() {}

    /** Called every client tick; keeps the snapshot in sync with Create's network version counter. */
    public static void tick() {
        ticksSinceRebuild++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            cache = EMPTY;
            cachedDim = null;
            cachedVersion = -1;
            stopRequestingTrains();
            return;
        }
        maybeRebuild(mc.level.dimension());
        tickTrains(mc.level.dimension());
        tickOfficialRenderer(mc.level.dimension());
    }

    /**
     * Keeps Create's own train map raster up to date for the dimension the player is in.
     *
     * <p>Create only refreshes it while its world map screen is open ({@code XaeroTrainMap.tick()}),
     * so when the minimap is allowed to use the OFFICIAL renderer this mod has to drive the same
     * public entry point ({@code TrainMapManager.tick(dimension)}); it only redraws when Create's
     * network version, dimension or colour theme actually changed.</p>
     */
    private static void tickOfficialRenderer(ResourceKey<Level> dimension) {
        if (TrainOverlayConfig.renderMode() == TrainOverlayConfig.RenderMode.VECTOR) {
            return;
        }
        try {
            // Never drive the shared raster while the client has no graphs yet: TrainMapRenderer caches
            // an "empty" result stamped with the current network version, and because that version does
            // not change when the graph sync arrives later, Create's own world map would stay empty too.
            boolean empty = CreateClient.RAILWAYS.trackNetworks.isEmpty();
            if (empty) {
                return;
            }
            if (!repairedRaster) {
                repairedRaster = true;
                // One-shot repair for a raster that a previous version cached while empty.
                TrainMapRenderer.INSTANCE.trackingVersion = -1;
                TrainMapRenderer.INSTANCE.trackingDim = null;
            }
            TrainMapManager.tick(dimension);
        } catch (Throwable ignored) {
            // Create missing or not ready yet; the AUTO mode will fall back to vectors.
        }
    }

    /**
     * Train positions come from Create's own train map sync ({@code TrainMapSyncClient}), the same
     * packet the world map uses. Asking for it while the overlay is on is exactly what opening the
     * world map does, so nothing new is sent to the server that Create would not send anyway.
     */
    private static void tickTrains(ResourceKey<Level> dimension) {
        if (!TrainOverlayConfig.enabled() || !TrainOverlayConfig.SHOW_TRAINS.get()
                || TrainOverlayConfig.DEBUG_SYNTHETIC.get()) {
            stopRequestingTrains();
            trainCache = List.of();
            return;
        }
        try {
            TrainMapSyncClient.requestData();
            requestingTrains = true;
            trainCache = collectTrains(dimension);
        } catch (Throwable t) {
            stopRequestingTrains();
            trainCache = List.of();
        }
    }

    private static void stopRequestingTrains() {
        if (!requestingTrains) {
            return;
        }
        try {
            TrainMapSyncClient.stopRequesting();
        } catch (Throwable ignored) {
            // Create not present / reloaded: nothing to release.
        }
        requestingTrains = false;
    }

    private static List<TrainMarker> collectTrains(ResourceKey<Level> dimension) {
        List<TrainMarker> out = new ArrayList<>();
        for (Train train : CreateClient.RAILWAYS.trains.values()) {
            TrainMapSync.TrainMapSyncEntry entry = TrainMapSyncClient.currentData.get(train.id);
            if (entry == null || entry.dimensions == null || entry.positions == null) {
                continue;
            }
            int carriages = Math.min(train.carriages.size(), entry.dimensions.size());
            for (int i = 0; i < carriages; i++) {
                if (entry.dimensions.get(i) != dimension) {
                    continue;
                }
                Vec3 front = entry.getPosition(i, true, 1.0);
                Vec3 back = entry.getPosition(i, false, 1.0);
                // The station screen's "Color on Maps" index is NOT a DyeColor: Create's map picks a cell
                // of its 4x4 train sprite sheet (row = index / 4, col = index % 4) in
                // TrainMapManager.drawTrains. These are the body colours sampled from
                // assets/create/textures/gui/trainmap_sprite_sheet.png (Create 6.0.10).
                int index = Mth.clamp(train.mapColorIndex, 0, 15);
                int rgb = TRAIN_COLOURS[index];
                Integer previous = lastTrainColors.put(train.id, rgb);
                if (previous == null || previous != rgb) {
                    org.slf4j.LoggerFactory.getLogger("minimaptrainoverlay").debug(
                            "train colour: name={} mapColorIndex={} rgb={}",
                            train.name.getString(), index, String.format("%06X", rgb));
                }
                out.add(new TrainMarker(front.x, front.z, back.x, back.z, rgb));
            }
        }
        return out;
    }

    public static List<TrainMarker> trainsFor(ResourceKey<Level> dimension) {
        if (TrainOverlayConfig.DEBUG_SYNTHETIC.get()) {
            return syntheticTrains();
        }
        return dimension == null ? List.of() : trainCache;
    }

    /** Debug counterpart of the real train markers, so the marker code path is visible too. */
    private static List<TrainMarker> syntheticTrains() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return List.of();
        }
        double cx = mc.player.getX();
        double cz = mc.player.getZ();
        List<TrainMarker> out = new ArrayList<>(3);
        for (int i = 0; i < 3; i++) {
            double angle = i * Math.PI * 2.0 / 3.0;
            double x = cx + Math.cos(angle) * 40.0;
            double z = cz + Math.sin(angle) * 40.0;
            double tx = Math.cos(angle + Math.PI / 2.0) * 2.5;
            double tz = Math.sin(angle + Math.PI / 2.0) * 2.5;
            out.add(new TrainMarker(x + tx, z + tz, x - tx, z - tz, 0xE8F9F9));
        }
        return out;
    }

    public static List<Segment> forDimension(ResourceKey<Level> dimension) {
        if (dimension == null) {
            return EMPTY;
        }
        maybeRebuild(dimension);
        return cache;
    }

    private static void maybeRebuild(ResourceKey<Level> dimension) {
        boolean debug = TrainOverlayConfig.DEBUG_SYNTHETIC.get();
        int version = CreateClient.RAILWAYS.version;
        int networks = CreateClient.RAILWAYS.trackNetworks.size();
        double spacing = TrainOverlayConfig.sampleSpacing();

        boolean dimensionChanged = dimension != cachedDim;
        boolean structural = dimensionChanged
                || networks != cachedNetworks
                || spacing != cachedSpacing
                || debug != cachedDebug;
        boolean versionChanged = version != cachedVersion;
        // Create syncs its track graphs to a joining client a moment *after* the world is up, and that
        // sync does not necessarily bump the version counter. Without this retry an empty snapshot
        // would stick until the player edits a track and changes something - which is exactly the
        // "I have to place a rail before the lines show up" symptom.
        boolean retryEmpty = !debug && cache.isEmpty() && emptyRetries < 60 && ticksSinceRebuild >= 20;

        if (!structural && !versionChanged && !retryEmpty) {
            return;
        }
        if (!structural && !retryEmpty && ticksSinceRebuild < 10) {
            // Plain version churn (trains moving, signals); 10 ticks is plenty for a cosmetic overlay.
            return;
        }

        ticksSinceRebuild = 0;
        if (dimensionChanged) {
            emptyRetries = 0;
        }
        cachedDim = dimension;
        cachedVersion = version;
        cachedNetworks = networks;
        cachedSpacing = spacing;
        cachedDebug = debug;
        try {
            cache = debug ? buildSynthetic() : build(dimension, spacing);
        } catch (Throwable t) {
            cache = EMPTY;
        }
        if (!debug) {
            emptyRetries = cache.isEmpty() ? emptyRetries + 1 : 0;
        }
    }

    private static List<Segment> build(ResourceKey<Level> dimension, double spacing) {
        int max = TrainOverlayConfig.maxSegments();
        List<Segment> out = new ArrayList<>();
        // Guards against an edge being visited twice (each connection exists in both nodes' maps).
        Map<TrackEdge, Boolean> seen = new IdentityHashMap<>();
        int graphCount = 0;
        int nodeCount = 0;
        int edgeCount = 0;

        for (TrackGraph graph : CreateClient.RAILWAYS.trackNetworks.values()) {
            graphCount++;
            for (TrackNodeLocation location : graph.getNodes()) {
                nodeCount++;
                if (location.dimension != dimension) {
                    continue;
                }
                TrackNode node = graph.locateNode(location);
                if (node == null) {
                    continue;
                }
                for (Map.Entry<TrackNode, TrackEdge> entry : graph.getConnectionsFrom(node).entrySet()) {
                    TrackEdge edge = entry.getValue();
                    if (edge == null || edge.isInterDimensional()) {
                        continue;
                    }
                    if (seen.put(edge, Boolean.TRUE) != null) {
                        continue;
                    }
                    TrackNode other = entry.getKey();
                    if (other == null || other.getLocation().dimension != dimension) {
                        continue;
                    }
                    appendEdge(out, graph, edge, spacing, max);
                    edgeCount++;
                    if (out.size() >= max) {
                        return out;
                    }
                }
            }
        }
        if (buildLogs < 25) {
            buildLogs++;
            org.slf4j.LoggerFactory.getLogger("minimaptrainoverlay").debug(
                    "build: graphs={} nodes={} edges={} segments={}", graphCount, nodeCount, edgeCount, out.size());
        }
        return out;
    }

    private static void appendEdge(List<Segment> out, TrackGraph graph, TrackEdge edge, double spacing, int max) {
        double length = edge.getLength();
        if (!(length > 0.01)) {
            // Degenerate edge: still contribute a dot-ish segment so the node is visible.
            Vec3 p = edge.getPosition(graph, 0.0);
            Vec3 q = edge.getPosition(graph, 1.0);
            out.add(new Segment(p.x, p.z, p.y, q.x, q.z, q.y));
            return;
        }
        int steps = Mth.clamp((int) Math.ceil(length / Math.max(spacing, 0.5)), 1, 96);
        Vec3 prev = edge.getPosition(graph, 0.0);
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3 next = edge.getPosition(graph, t);
            out.add(new Segment(prev.x, prev.z, prev.y, next.x, next.z, next.y));
            prev = next;
            if (out.size() >= max) {
                return;
            }
        }
    }

    /**
     * Debug geometry: a ring plus a couple of branches around the player, so the overlay can be
     * verified visually without a built railway.
     */
    private static List<Segment> buildSynthetic() {
        List<Segment> out = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return out;
        }
        double cx = mc.player.getX();
        double cz = mc.player.getZ();
        double y = mc.player.getY();
        int steps = 72;
        double radius = 40.0;
        double prevX = cx + radius;
        double prevZ = cz;
        for (int i = 1; i <= steps; i++) {
            double angle = i / (double) steps * Math.PI * 2.0;
            double x = cx + Math.cos(angle) * radius;
            double z = cz + Math.sin(angle) * radius;
            out.add(new Segment(prevX, prevZ, y, x, z, y));
            prevX = x;
            prevZ = z;
        }
        // Two straight branches leaving the ring.
        for (int branch = 0; branch < 2; branch++) {
            double dirX = branch == 0 ? 1.0 : 0.0;
            double dirZ = branch == 0 ? 0.0 : 1.0;
            for (int i = 0; i < 12; i++) {
                double x1 = cx + dirX * (radius + i * 6.0);
                double z1 = cz + dirZ * (radius + i * 6.0);
                double x2 = cx + dirX * (radius + (i + 1) * 6.0);
                double z2 = cz + dirZ * (radius + (i + 1) * 6.0);
                out.add(new Segment(x1, z1, y, x2, z2, y));
            }
        }
        return out;
    }
}
