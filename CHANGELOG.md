# Changelog

## 1.0.0

First release.

* Create's railway network drawn on Xaero's Minimap, under waypoints and entity icons.
* Trains drawn with the station screen's *Color on Maps* colour, read from `Train.mapColorIndex` (the
  same 4×4 sprite-sheet palette Create itself uses).
* Three render modes: `AUTO` (Create's own renderer when the minimap is square and locked north, vector
  otherwise), `OFFICIAL`, and `VECTOR`.
* `OFFICIAL` reuses `TrainMapManager.renderAndPick(...)` with picking disabled, scissored to the frame,
  with depth/blend/shader-colour restored afterwards so shader pipelines are not disturbed.
* Adjustable line width, colour (or follow Create's theme), opacity, height fade, track sampling,
  segment cap and train marker size.
* In-game configuration through F9, an `XTO` button on Xaero's world map screen, or NeoForge's Mods list.
* English, Simplified Chinese and Traditional Chinese localisation.
* Network snapshot is rebuilt when Create's graph count or version changes, and retried while empty, so
  the overlay appears as soon as you join a world.
