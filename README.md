# Xaero Minimap Train Overlay

Draws **Create's railway network on Xaero's Minimap**.

You already get the train-network overlay on Xaero's *World Map* (natively in Create 6.0.7+, or via
`Xaero Train Map` on older builds). The minimap had nothing: trains showed up as bare entity dots
with no hint that a rail line existed underneath them. This mod fills that gap with the **same
geometry and the same colour theme** the world map uses.

No mixins. No server side. Client-only.

![Overlay on the minimap](docs/minimap-overlay.png)

*Rendered with `debugSyntheticNetwork = true` (the debug ring) in a development world, so the
picture shows geometry the world does not contain. Same render path as a real network.*

---

## Requirements

| | |
|---|---|
| Minecraft | 1.21.1 |
| Loader | NeoForge 21.1.219+ (Create's own minimum) |
| [Create](https://modrinth.com/mod/create) | **6.0.7 – 6.x** (developed and tested against `6.0.10-281`) |
| [Xaero's Minimap](https://modrinth.com/mod/xaeros-minimap) | 25.3.5+ (tested with `26.6.0`) |
| [XaeroLib](https://modrinth.com/mod/xaerolib) | 1.0.0+ (required by modern Minimap versions) |

Xaero's World Map is **not** required — but if you run it, the minimap overlay and the world map
overlay show the exact same network, because both read the same client-side data.

The mod is declared `clientSideOnly`, so a server without it accepts players that have it, and a
server *with* it does not force anything on vanilla clients.

---

## What it draws

- **The whole railway network** as lines on the minimap, clipped to the minimap's circle or square.
- **Trains**, as markers on top of those lines, from Create's own train-map sync data.
- Colours follow **Create's train map theme** (`Options → Train Map Colour Theme`). The default `RED`
  theme is actually the purple `#7C57D4` you see on the world map; `GREY` and `WHITE` are reproduced
  too, and you can set any colour you like.
- Height fade is copied 1:1 from Create (`alpha = 32 + (y - minBuildHeight) / 4`), so a track deep in
  a tunnel is faint and a surface line is solid — the same rule as the world map.
- A faint black outline is drawn under each line, like Create does, so the network stays readable
  over bright terrain.

### Drawing order

The overlay is registered with a render order **below** Xaero's own markers, so:

1. railway lines,
2. train markers,
3. **your waypoints, player arrow and entity/radar icons on top.**

Entity dots are never hidden by the network — that was the whole point of the mod.

---

## Configuration

`config/xaerotrainoverlay-client.toml`, or in game through **F9** / the **XTO** button on Xaero's
world map screen / **Mods → Config** on the main menu (NeoForge's generated screen, every option
below has a proper widget).

| Option | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Master switch |
| `renderMode` | `AUTO` | See below |
| `followCreateTheme` | `true` | Reuse Create's train map theme colour |
| `customColor` | `7C57D4` | Line colour when `followCreateTheme = false` (hex RGB) |
| `thickness` | `1` | Vector line width in minimap pixels (1 = same weight as Create's own tracks) |
| `opacity` | `255` | Global opacity multiplier |
| `heightFade` | `true` | Fade by altitude, same formula as Create |
| `sampleSpacingBlocks` | `4` | Resample step along each track (smaller = smoother curves) |
| `maxSegments` | `30000` | Safety cap for very large networks |
| `showTrains` | `true` | Draw trains; while on, the client polls Create's train map sync like the world map does |
| `trainMarkerScale` | `1.0` | Vector renderer train marker size (0.3–4.0) |
| `clipOfficialToFrame` | `false` | Clip the official raster to the minimap frame (see note below) |
| `debugSyntheticNetwork` | `false` | Draw a synthetic ring instead of Create data |

### Render modes

| Mode | Behaviour |
|---|---|
| `AUTO` (default) | Use **Create's own renderer** when the minimap is **square and locked north** (that is the only configuration its north-up block raster can line up with), otherwise fall back to the vector renderer. |
| `OFFICIAL` | Always call Create's `TrainMapManager.renderAndPick(...)`. Rotated or circular minimaps will look wrong. |
| `VECTOR` | Always use this mod's segment renderer. Works with any rotation, zoom and circular minimaps. |

The active mode is logged once when it changes:

```
[xaerotrainoverlay/]: render mode: OFFICIAL (square=true, northUp=true, ps=0.0, pc=1.0, zoom=1.0)
```

**To make `AUTO` use Create's renderer:** Xaero's Minimap settings → minimap shape = *Square*, and
*Lock North* = on. With a rotating or circular minimap the vector renderer is used, by design.


---

## How it works

1. **Data** — `CreateClient.RAILWAYS.trackNetworks` holds the client-side `TrackGraph` of every
   railway network Create has synced. This is the very same structure
   `TrainMapManager.redrawAll(...)` rasterises for the world map. The mod walks the graph, samples
   each `TrackEdge` with `TrackEdge.getPosition(graph, t)` (so bezier curves come out curved), and
   caches a flat list of world-space line segments per dimension. The cache is rebuilt only when
   Create's network version counter changes.
2. **Trains** — `TrainMapSyncClient` (the packet Create's world map requests) provides carriage bogey
   positions per train; each carriage is drawn as a capsule between its two bogeys.
3. **Hook** — Xaero's Minimap exposes an element render API (`MinimapElementRenderer` /
   `MinimapElementRendererHandler`). The mod registers one renderer on the `OVER_MINIMAP` handler
   obtained from `HudMod.INSTANCE.getMinimap()`. This is the supported extension point, so **no
   mixins** are involved.
4. **Projection** — Xaero hands each element a pose already translated to that element's screen
   position. The mod registers a single anchor element on the map centre and reproduces Xaero's own
   mapping for everything else:

   ```
   pixelX = (ps * dx - pc * dz) * zoom
   pixelY = (pc * dx + ps * dz) * zoom
   ```

   `ps`, `pc` (map rotation), `zoom` (pixels per block) and the minimap half-size are the private
   fields Xaero's over-map handler fills in every frame; they are read through reflection (including
   superclasses, because the instance handed out is the legacy `xaero.common...` subclass) and
   degrade gracefully to "overlay off" if a future version renames them.

---

## Building

```bash
./gradlew build
```

The jar lands in `build/libs/xaerotrainoverlay-1.0.0.jar`.

Dev client (Create, Ponder, Flywheel and Xaero's Minimap are pulled from their mavens; Create's
optional compat partners are excluded so they cannot break the dev environment):

```bash
./gradlew runClient
```

---

## Verification status

- **Vector renderer**: verified in a real 1.21.1 / NeoForge 21.1.219 client with Create 6.0.10-281,
  Xaero's Minimap 26.6.0, XaeroLib 1.7.3 **and XaeroPlus 2.37.2** — lines, clipping to the minimap
  frame, train markers, colour and draw order under waypoints/entity icons (`docs/ingame.png`).
- **Official renderer**: the call into `TrainMapManager.renderAndPick(...)` runs without error inside
  Xaero's minimap pass and does not disturb the rest of the HUD, but its *alignment* could not be
  checked in the development world, because that world had no railway network to rasterise. The pose
  is derived analytically from Xaero's own mapping (`rotation = atan2(pc, ps)`), so it should land
  where the vector renderer puts the same track — please confirm on a real network.
- **Mode selection** is observable in the log (`render mode: ...`).
- **Official raster**: verified in game on a real track — the 1 px tracks line up with the vector
  result, and the world map keeps working (the mod no longer drives Create's raster while the client
  has no graphs, which used to cache an empty raster for both maps).
- **Open**: the official raster bleeds a few pixels over the minimap frame. Measured values on a
  854x480 window at GUI scale 2: `spec=63`, visible `half=57`, and the pose handed to element
  renderers is translated to `37.5,37.5` with scale `0.5` — that origin is **not** the minimap
  centre (which sits at about `77,103` in window pixels), so a scissor derived from it lands in the
  wrong place and can hide the whole overlay. `clipOfficialToFrame` (default off) keeps the scissor
  path available for experiments, but the correct rect has to come from Xaero's own minimap
  geometry rather than from the element pose.

---

## Known limitations

- **Height only affects opacity**, not the colour ramp: Create's raster map also darkens overlapping
  tracks and collisions, which a vector line cannot reproduce 1:1.
- Train markers snap to the latest sync packet (up to ~0.25 s stale) instead of being interpolated
  per frame.
- `showTrains` makes the client request train data continuously (one small packet every 5 ticks),
  exactly like leaving the world map open does. Disable it on metered servers.
- Segments crossing the minimap border are clipped geometrically; a track running exactly along the
  border can be cut by a fraction of a pixel.
- XaeroPlus is not tested against this mod (Xaero's own world map page warns about it in general).
- Only the network of the dimension you are looking at is drawn.

---

## Licence

MIT.
