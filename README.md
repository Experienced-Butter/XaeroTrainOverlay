# Minimap Train Overlay

An addon for **Xaero's Minimap** and **Create**: it draws Create's railway network — and the trains
running on it — on the minimap, where trains otherwise show up as bare entity dots with no hint that a
rail line runs underneath them. It is the same overlay Xaero's World Map already shows, on the minimap.

NeoForge client mod. No mixins, no server side, no extra dependencies beyond Create and Xaero's maps.

![Overlay on the minimap](docs/minimap-overlay.png)

*A real railway network on the minimap: tracks in Create's colour, the train marker sitting on top of
them, and waypoint icons above everything. Screenshot from an actual play session (square, north-locked
minimap).*

---

## Requirements

| | |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.219+ (the minimum Create itself declares) |
| [Create](https://modrinth.com/mod/create) | **6.0.7 – 6.x** (built and tested against `6.0.10-281`) |
| [Xaero's Minimap](https://modrinth.com/mod/xaeros-minimap) | 25.3.5+ (tested with `26.6.0`) |
| [XaeroLib](https://modrinth.com/mod/xaerolib) | 1.0.0+ (required by modern Minimap versions) |

Xaero's World Map is optional. When it is installed, the minimap overlay and the world map overlay
show the same network, because both read the same client-side data.

The mod is declared `clientSideOnly`, so servers without it accept players who have it, and servers
with it force nothing on vanilla clients.

---

## Two renderers, three modes

| Mode | Behaviour |
|---|---|
| `AUTO` (default) | Use **Create's own renderer** when the minimap is **square and locked north**, otherwise fall back to the vector renderer. |
| `OFFICIAL` | Always call Create's own train map renderer. Rotated or circular minimaps will look wrong — Create's map is a north-up block raster. |
| `VECTOR` | Always use this mod's own renderer. Works at any rotation, zoom and shape, and gives a real line width instead of a 1 px raster. |

The mode actually in use is logged once whenever it changes:

```
[minimaptrainoverlay/]: render mode: OFFICIAL (square=true, northUp=true, ps=1.0, pc=0.0, zoom=1.0)
```

`AUTO` therefore needs Xaero's Minimap set to **square** shape and **Lock North** on before it will
hand rendering to Create.

### What OFFICIAL reuses

`TrainMapManager.renderAndPick(...)` — Create's own pass, so tracks, station sprites and train sprites
are pixel-identical to the world map. Mouse coordinates are passed far outside the map, which switches
off its hover/pick logic (a minimap cannot use it anyway).

Two things are needed to make that call safe inside Xaero's HUD:

* the queued minimap geometry is flushed **before** the transform is applied, because Xaero's map
  blits are shader-based and read the model-view matrix at flush time;
* the raster is **scissored** to the visible minimap square (`clipOfficialToFrame`), because Xaero
  renders into a target slightly larger than the frame and Create's quads would otherwise bleed over
  the border.

### What VECTOR draws

* Tracks resampled from Create's graph, drawn 1 px wide with a black outline and a darker shade along
  one side, using Create's own palette and height-to-alpha formula.
* Trains as small shaded capsules between each carriage's two bogeys, coloured with the train's
  **"Color on Maps"** value from the station screen.

---

## Colours

Both renderers follow Create instead of inventing a palette:

* **Tracks** use Create's train map theme — `RED` (the default, `#7C57D4`), `GREY` (`#A8B5B5`) or
  `WHITE` (`#E8F9F9`), read live from `trainMapColorTheme`. Custom colours are a vector-only option.
* **Trains** use `Train.mapColorIndex`. That index is **not** a `DyeColor`: Create's map treats it as a
  cell of its 4×4 `trainmap_sprite_sheet.png` (`row = index / 4`, `col = index % 4`). The 16 body
  colours are sampled from that texture, so a lime train really is lime on both maps.
* **Height fade** is Create's formula, `alpha = 32 + (y - minBuildHeight) / 4`.

### Draw order

The overlay is registered below Xaero's own markers, so it renders as: railway lines → trains →
**your waypoints, player arrow and entity/radar icons on top**. Entity dots are never hidden.

---

## In-game settings

Three ways in, all opening NeoForge's generated config screen (sliders, toggles, live values):

1. **F9** anywhere.
2. The **XTO** button on Xaero's World Map screen — stacked directly under Create's own train map
   toggle, in the same style, because the two control the same feature.
3. **Mods → Minimap Train Overlay → Config** from the main menu.

Option labels and tooltips are translated in **English, 简体中文 and 繁體中文**; every other language
falls back to English. Numeric options state their valid range in the tooltip.

---

## Configuration

`config/minimaptrainoverlay-client.toml` — every option is also available in the in-game screen.

| Option | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Master switch |
| `renderMode` | `AUTO` | `AUTO` / `OFFICIAL` / `VECTOR`, see above |
| `followCreateTheme` | `true` | Use Create's train map theme colour for the vector renderer |
| `customColor` | `7C57D4` | Hex RGB line colour when `followCreateTheme` is off *(vector only)* |
| `thickness` | `1` | Line width in minimap pixels, 1–6; 1 matches Create's own tracks *(vector only)* |
| `heightFade` | `true` | Fade low tracks out, Create's formula *(vector only)* |
| `opacity` | `255` | Global opacity multiplier, 0–255 *(vector only)* |
| `sampleSpacingBlocks` | `4` | Resample step along each track, 1–32 *(vector only)* |
| `maxSegments` | `30000` | Safety cap on cached segments, 256–200000 *(vector only)* |
| `showTrains` | `true` | Draw trains; while on, the client polls Create's train map sync like the world map does |
| `trainMarkerScale` | `0.75` | Train marker size, 0.3–4.0; 0.75 matches the official look *(vector only)* |
| `clipOfficialToFrame` | `true` | Scissor Create's raster to the minimap frame |
| `debugSyntheticNetwork` | `false` | Draw a synthetic ring instead of Create data, for worlds without rails |

---

## How it works

1. **Data** — `CreateClient.RAILWAYS.trackNetworks` holds the client-side `TrackGraph` per network,
   the same structure `TrainMapManager.redrawAll(...)` rasterises for the world map. Each
   `TrackEdge` is sampled with `TrackEdge.getPosition(graph, t)`, so bezier curves come out curved.
   The snapshot is rebuilt when Create's network version changes **or** the number of synced graphs
   changes, and retried while empty — Create syncs graphs a moment after the join without necessarily
   bumping its version counter, and without that retry the overlay (and Create's own map) would stay
   empty until a track was edited.
2. **Trains** — `TrainMapSyncClient` (the packet Create's world map requests) gives the bogey positions
   per carriage; `Train.mapColorIndex` gives the colour.
3. **Hook** — Xaero's Minimap exposes an element render API. One renderer is registered on the
   `OVER_MINIMAP` handler from `HudMod.INSTANCE.getMinimap()`, at render order `-100`, i.e. below
   Xaero's waypoints (100) and entity radar.
4. **Projection** — Xaero hands each element a pose already translated to that element's screen
   position. The mod registers a single anchor element on the map centre and reproduces Xaero's own
   mapping for everything else:

   ```
   pixelX = (ps * dx - pc * dz) * zoom
   pixelY = (pc * dx + ps * dz) * zoom
   ```

   `ps`, `pc`, `zoom` and the minimap half-size are the private fields Xaero's over-map handler fills
   in every frame; they are read reflectively (including superclasses — the instance handed out is the
   legacy `xaero.common...` subclass) and degrade to "overlay off" if a future version renames them.

---

## Building

```bash
./gradlew build
```

The jar lands in `build/libs/minimaptrainoverlay-1.0.0.jar`.

```bash
./gradlew runClient
```

pulls Create, Ponder, Flywheel, Xaero's Minimap and XaeroLib from their mavens. Create's optional
compat partners (JourneyMap, FTB Chunks, JEI, Create Crafts & Additions…) are excluded, because their
own setup is not present in a dev client and they crash on their own.

---

## Verification status

Tested in a real 1.21.1 / NeoForge 21.1.219 client with Create 6.0.10-281, Xaero's Minimap 26.6.0,
XaeroLib 1.7.3 **and XaeroPlus 2.37.2** (an instance matching a typical modpack):

* tracks and trains render on the minimap at normal and enlarged size, square and north-locked;
* the official raster is pixel-comparable to the world map, does not bleed past the frame with
  `clipOfficialToFrame` on, and leaves the rest of the HUD untouched;
* train colour follows the station screen's "Color on Maps" value live (logged on every change);
* the overlay appears immediately after joining a world, without editing a track first;
* the world map's own overlay keeps working while this mod is installed.

Not covered: rotated and circular minimap layouts were exercised only through the vector renderer's
math, not by eye on every GUI scale.

---

## Known limitations

* `OFFICIAL` is a north-up block raster at 1 px per block. On a rotated or circular minimap it will be
  misaligned by design — that is exactly what `AUTO` and `VECTOR` are for.
* **Shader mods**: Create's raster blit mixes its own render type into Xaero's minimap pass, and that
  flush can upset shader pipelines. This mod therefore snapshots and restores depth test, blend and
  shader colour around Create's pass, and never lets a pipeline exception escape into Xaero's
  renderer. Tested with Iris + Distant Horizons in a 350-mod pack.
* `showTrains` keeps a small train-data request going (one packet every 5 ticks), the same traffic as
  leaving the world map open. Turn it off on metered servers.
* Train markers snap to the latest sync packet (up to ~0.25 s stale) rather than being interpolated
  per frame.
* Only the network of the dimension currently mapped is drawn.
* The 16 train colours are sampled from Create 6.0.10's sprite sheet. If a future Create re-authors that
  texture, the table in `TrackData.TRAIN_COLOURS` needs re-sampling.

---

## Licence

MIT.

---

## Repository name

The GitHub repository is still called `XaeroTrainOverlay` — that is its historical name, kept so old
links keep working. The mod itself is **Minimap Train Overlay** (`modId: minimaptrainoverlay`); the
repository name has no effect on the jar, the mod id or the config file.
