# Better Leaf Drops

Control exactly what leaves drop in Minecraft. Scale the vanilla stick, apple and
sapling drops up or down, or define per-leaf rules for which leaves can drop what.
With the default config nothing changes - leaves drop exactly like vanilla, only
more or less when you ask for it.

**CurseForge: https://www.curseforge.com/minecraft/mc-mods/better-leaf-drops**

## Supported versions

| Minecraft | Loaders |
|---|---|
| 1.12.2 | Forge |
| 1.20.1 | Forge, Fabric |
| 1.21.1 | Forge, Fabric, NeoForge |
| 1.21.11 | Fabric, NeoForge |
| 26.3 | Fabric, NeoForge |

## Configuration

`config/betterleafdrops.json` is created with defaults on first launch:

```json
{
  "schema_version": 1,
  "enabled": true,
  "defaults": {
    "multipliers": {
      "minecraft:stick": 1.0,
      "minecraft:apple": 1.0,
      "#saplings": 1.0
    },
    "allowed_drops": ["*"],
    "apply_to": {
      "player_break": true,
      "natural_decay": true,
      "explosion": false,
      "other": false
    },
    "respect_silk_touch_and_shears": true
  },
  "rules": {
    "minecraft:oak_leaves": {
      "multipliers": { "minecraft:apple": 2.0 }
    }
  }
}
```

- `multipliers` - 0 disables a drop, 2 doubles it, 1.5 means 1.5x on average
  (stochastic rounding, never truncated down). `#saplings` matches every sapling.
- `allowed_drops` - `*` allows everything vanilla produces; or list exact item ids
  and `#saplings`.
- `rules` - per-leaf overrides keyed by block id or tag (`#minecraft:leaves`).
  Resolution: defaults, then matching tag rules in order, then the exact id.
  Unspecified fields inherit.
- Shears and silk touch are never touched: the leaf block itself is not transformed.

## Architecture

Each version folder is an independent Gradle project. The shared core
(`LeafDropRules`, `LeafDropsConfig`) is pure Java with no Minecraft types; each
variant only adapts its loader's loot pipeline:

- 1.12.2 Forge - `HarvestDropsEvent`
- 1.20.1/1.21.1/1.21.11/26.3 Fabric - Mixin on the loot-table generation path
- modern Forge/NeoForge - Global Loot Modifier

## Building

All builds, tests and verification run **only on GitHub Actions** - never locally.
See `GITHUB_ONLY_POLICY.md` in the parent workspace and `.github/workflows/build.yml`.
