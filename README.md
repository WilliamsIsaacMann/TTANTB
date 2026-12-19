# Things That Are Near Fire Turn Black

Blocks near fire slowly turn black from smoke, and fade back once the fire is gone.
**Status: unfinished** - kept for later; see "Remaining work" below.

## What it does

- Every block position keeps a smoke level that rises while fire is nearby and decays after.
- The block's pixels are darkened up to `max_darkening_percent` (default 70%).
- Almost fully burnt blocks are ~70% grey; a fully burnt block renders black.
- Config (`config/ttantb.json`): `enabled`, `max_darkening_percent`, `fire_radius`,
  `rise_per_second`, `decay_per_second`, `refresh_interval_ms`.

## Variant status

One Gradle project per loader/version. The CI matrix lists only implemented variants.

| Variant | Status |
|---|---|
| 1.12.2-forge | done (verified) |
| 1.20.1-fabric | done (verified) |
| 1.21.1-fabric | done (verified) |
| 1.21.11-fabric | done (verified) |
| 1.20.1-forge | remaining |
| 1.21.1-forge | remaining |
| 1.21.1-neoforge | remaining |
| 1.21.11-neoforge | remaining |
| 26.3-fabric | remaining |
| 26.3-neoforge | remaining |

## Remaining work

Convert the remaining variants: copy the shared core (`DarknessRules`, `TTANTBConfig`,
`SmokeLevelStorage`), write the variant's `TTANTBRuntime` + render hook, update its metadata,
add it to the CI matrix.

Render hooks differ per version:

- Modern Fabric: mixin on `ModelBlockRenderer.tesselateBlock` - the method descriptor changes
  between versions, check mappings.dev before editing.
- 1.12.2 Forge: `ColorHandlerEvent.Block` with a per-position `IBlockColor`. Gotchas: `BlockColors`
  keeps ONE handler per block, so for vanilla-tinted blocks (grass/leaves/water) the handler
  reproduces the vanilla biome tint and multiplies it by the burn shade - skip only blocks whose
  tint we do not reproduce (redstone wire, stems). Chunk meshes bake vertex colours so animating
  needs `world.markBlockRangeForRenderUpdate` near fires (~1 Hz). Sugar cane is `Blocks.REEDS`,
  lily pad is `Blocks.WATERLILY`.

## Building

Builds run only on GitHub Actions (`.github/workflows/build.yml`) - never locally.

## Download

Not published yet.
