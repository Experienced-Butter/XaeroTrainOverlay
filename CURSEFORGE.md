# Minimap Train Overlay

**Create's railway network on Xaero's Minimap** — the overlay you already know from the world map, finally
where you actually look while driving a train.

NeoForge, client-side only. No mixins, no server install, no commands.

![The overlay on the minimap](https://raw.githubusercontent.com/Experienced-Butter/XaeroTrainOverlay/main/docs/minimap-overlay.png)

---

## What it does

* **Draws the whole railway network on the minimap** — every Create track, following bezier curves, so a
  train's purple entity dot finally has a line under it.
* **Draws the trains too**, coloured with the exact colour you picked in the station screen's
  *"Color on Maps"* setting.
* **Looks like Create's own map**: 1 px tracks, black outline, darker shade on one side, and the same
  height fade, so the minimap and the world map agree with each other.
* **Never hides your markers**: tracks are drawn underneath, your waypoints, player arrow and entity
  icons stay on top.

## Two ways to draw it

| Mode | What happens |
|---|---|
| **AUTO** (default) | Uses Create's own train map renderer when the minimap is **square and locked north** (the only layout its north-up raster fits), otherwise the built-in line renderer. |
| **OFFICIAL** | Always Create's renderer — identical pixels to the world map, including station and train sprites. |
| **VECTOR** | Always the built-in renderer. Works at any rotation, any zoom, circular minimaps, and gives you a real line width. |

## Settings

Everything is adjustable in game: press **F9**, click the **XTO** button on Xaero's world map screen
(next to Create's own train-map toggle), or use *Mods → Minimap Train Overlay → Config*.

Line width, colour (or follow Create's theme), opacity, height fade, track sampling, train marker size,
and a switch for each half of the feature. Tooltips and labels are in **English, 简体中文 and 繁體中文**;
other languages fall back to English.

## Requirements

| | |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.219 or newer |
| Create | 6.0.7 – 6.x |
| Xaero's Minimap | 25.3.5 or newer |
| XaeroLib | 1.0.0 or newer (required by modern Minimap versions) |

Xaero's World Map is optional — when present, both maps show the same network.

## Notes

* Works with a rotating or circular minimap only in `VECTOR` mode; `AUTO` switches to it automatically.
* `showTrains` keeps a small train-data request running, the same traffic as leaving the world map open.
* Tested with Create 6.0.10-281, Xaero's Minimap 26.6.0, XaeroLib 1.7.3, NeoForge 21.1.219, including a
  350-mod pack with Iris and Distant Horizons.
* MIT licensed. Source and issue tracker on GitHub.
