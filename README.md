# Mystical Cloched Seeds

[![Build](https://github.com/brennocoelho/MysticalClochedSeeds/actions/workflows/build.yml/badge.svg)](https://github.com/brennocoelho/MysticalClochedSeeds/actions/workflows/build.yml)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-62B47A)
![Mod Loader](https://img.shields.io/badge/Mod%20Loader-NeoForge-EA5B23)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**Mystical and intensive cultivation in the Immersive Engineering Garden Cloche.**

Mystical Cloched Seeds (MCS) is a compatibility addon for Minecraft 1.21.1 (NeoForge), connecting Mystical Agriculture and Immersive Engineering through configurable industrial cultivation. Mystical Agradditions is optional.

## Features

### Mystical Cultivation

- Grow supported Mystical Agriculture crops on Dirt and Inferium through Supremium Farmland, with optional Insanium Farmland for Tier 1–5 crops.
- Matching and higher-tier soils reduce growth time; lower-tier soils increase it.
- Essence Farmlands enable configurable secondary seed chances, respecting MA's secondary seed setting. Dirt and Tier 6 crops do not produce extra MA seeds.
- Configurable essence outputs and Fertilized Essence chances, including an Inferium yield bonus on higher-tier soil.
- Runtime recipe balance at server startup and global datapack reload.

### Intensive Cultivation

Grow wheat, carrots, potatoes, beetroot, pumpkins, melons, torchflowers, pitcher plants and Industrial Hemp on Essence Farmlands. Higher-tier soils produce larger batches in longer cycles, with modest incremental efficiency gains. Original IE recipes remain unchanged.

Default balance uses `batch = 1 + tier`, `throughput = 1 + 0.10 × tier`, and `time = round(original time × batch / throughput)`.

| Soil | Batch | Relative cycle time | Theoretical throughput |
| --- | ---: | ---: | ---: |
| Dirt (IE original) | 1× | 1.00× | 100% |
| Inferium | 2× | 1.82× | 110% |
| Prudentium | 3× | 2.50× | 120% |
| Tertium | 4× | 3.08× | 130% |
| Imperium | 5× | 3.57× | 140% |
| Supremium | 6× | 4.00× | 150% |
| Insanium (optional) | 7× | 4.38× | 160% |

Secondary output expectations are multiplied by the batch size. The integer portion is guaranteed, and the fractional portion is the chance of one additional item. This preserves expected yield, not the original random distribution. MCS adds no Fertilized Essence to regular crops. Cruxed Farmlands are excluded from Intensive Cultivation.

Actual production depends on IE growth modifiers, energy, fluid, fertilizer and output space. Longer cycles require sustained operation. Recipes are derived from the loaded IE originals, retaining seed ingredients, render functions and fluid requirements. Missing or incompatible sources and oversized outputs are skipped with warnings. The `mysticalclochedseeds:regular/` recipe ID prefix is reserved for runtime generation.

### Tier 6 crops and Cruxed Farmlands (optional)

| Cruxed Farmland | Additional mod required |
| --- | --- |
| Nether Star | None beyond Mystical Agradditions |
| Dragon Egg | None beyond Mystical Agradditions |
| Gaia Spirit | Botania |
| Awakened Draconium | Draconic Evolution |
| Neutronium | Avaritia |
| Nitro Crystal | Powah |

All six require Mystical Agradditions. Only available integrations register blocks, items and recipes. Each is crafted in the Mystical Agriculture Awakening Altar using its corresponding Crux, four Supremium Farmlands and Insanium Essence (16 in each of four Essence Vessels).

Cruxed Farmlands support the matching Tier 6 crop in the Garden Cloche and replace the separate Crux requirement in the world, while preserving other native crop checks. The original farmland-and-Crux arrangement still works. Each block has original assets, Epic rarity and localized English/Portuguese tooltips. The soil resists trampling and does not revert to dirt when dry; moisture can still decrease.

### Advancements

- **Under Glass:** configure a compatible MCS seed/soil combination while a Garden Cloche menu is open.
- **Awakened Earth:** obtain a Cruxed Farmland (requires Mystical Agradditions).
- Custom advancement tab background inspired by Dragon Egg Cruxed Farmland.

## Configuration

The common configuration is `config/mysticalclochedseeds-common.toml`. Default values:

```toml
[cloche]
baseGrowthTime = 1200
sameTierSeedChance = 0.20
otherTierSeedChance = 0.10
fertilizedEssenceChance = 0.10

[essenceOutputs]
overrideEssenceDrops = true
tier1 = 1
tier2 = 1
tier3 = 1
tier4 = 1
tier5 = 1
tier6 = 1

[regularCrops]
enableEssenceFarmlandCompatibility = true
batchMultiplierPerTier = 1
efficiencyBonusPerTier = 0.10

[diagnostics]
debugLogging = false
```

After configuration changes are loaded, run `/reload` or restart the server to rebuild recipes. `overrideEssenceDrops = false` preserves loaded essence outputs, while managed growth and drop chances remain active. Regular crop settings are independent: batch increase accepts 1–3, efficiency bonus accepts 0.0–0.20, and disabling compatibility removes generated regular recipes. Higher custom multipliers can cause recipes to be skipped when outputs exceed stack or entry limits.

### Diagnostics

Commands require permission level 2 and write to the game/server log. Automatic startup/reload diagnostics are disabled by default.

| Command | Purpose |
| --- | --- |
| `/mcsdebug` | Inspect Garden Cloches in the player's loaded chunk |
| `/mcsdebug <x> <y> <z>` | Inspect a specific loaded Cloche |
| `/mcsdebug recipes` | Summarize loaded recipes |
| `/mcsdebug recipes <recipe_id>` | Inspect a recipe definition |
| `/mcsdebug recipes tier <1-6>` | List Mystical crop recipes by tier |
| `/mcsdebug recipes regular` | List Intensive Cultivation recipes |
| `/mcsdebug recipes all` | List all MCS Cloche recipes |
| `/mcsdebug recipes conflicts` | Detect overlapping recipe ingredient examples |

Diagnostics are read-only and do not choose recipe priority. Conflict checks may not exhaust custom ingredient predicates. IE remains responsible for recipe selection.

## Requirements

| Component | Requirement |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.240+ |
| Immersive Engineering | 12.4.2+ |
| Mystical Agriculture | 8.0.16+ |
| Cucumber Library | Compatible version (8.0.12 in development) |
| Mystical Agradditions | 8.0.14+ (optional) |
| Java | 21 |

**Compatibility warning:** Do not install alongside Mystical Engineering; overlapping recipes may conflict.

Testing is focused on the listed development versions. Dedicated-server operation, newer MA settings such as `requiresEffectiveFarmland = true`, and extreme configurations have not been verified for 1.2.0.

## Installation

1. Install Minecraft 1.21.1 and NeoForge.
2. Install [Immersive Engineering](https://www.curseforge.com/minecraft/mc-mods/immersive-engineering), [Mystical Agriculture](https://www.curseforge.com/minecraft/mc-mods/mystical-agriculture) and [Cucumber Library](https://www.curseforge.com/minecraft/mc-mods/cucumber).
3. Optionally install [Mystical Agradditions](https://www.curseforge.com/minecraft/mc-mods/mystical-agradditions) and supported integration mods.
4. Place the MCS JAR in the `mods` folder and launch the game.

## Building from source

```bash
git clone https://github.com/brennocoelho/MysticalClochedSeeds.git
cd MysticalClochedSeeds
./gradlew clean build
```

On Windows use `gradlew.bat clean build`. The JAR is in `build/libs/`. Use Java 21.

To launch a development client without Mystical Agradditions:

```powershell
.\gradlew.bat runClient -PwithoutAgradditions=true
```

This flag affects only the local development runtime, not the published JAR.

## Changelog

See [CHANGELOG.md](CHANGELOG.md).

## Roadmap

- [x] Original 16×16 Essence Farmland textures, replacing earlier Minecraft-derived textures.
- [x] Optional Insanium and Tier 6 Cruxed Farmland integration.
- [x] Configurable runtime balance and recipe diagnostics.
- [x] Advancements, Epic rarity and localized tooltips.
- [x] Intensive Cultivation.
- [ ] Separate diagnostic report export.
- [ ] Repository and release cleanup of historical Minecraft-derived assets.
- [ ] Dynamic farmland tinting and removal of redundant temporary textures.
- [ ] Custom crafting effects.
- [ ] Expanded compatibility testing and dedicated-server environments.

## Contributing

Bug reports, feature requests and contributions are welcome. [Open an issue](https://github.com/brennocoelho/MysticalClochedSeeds/issues) or [submit a pull request](https://github.com/brennocoelho/MysticalClochedSeeds/pulls).

## Credits & Attribution

Compatibility between Mystical Agriculture and Immersive Engineering's Garden Cloche has a long history within the Minecraft modding community, dating back to at least the Minecraft 1.12 era.

[Mystical Engineering](https://github.com/DragonBlak/Mystical-Engineering), developed by **DragonBlak**, served as an early inspiration for Mystical Cloched Seeds on Minecraft 1.21.1.

Mystical Cloched Seeds has since evolved in its own direction, introducing its own architecture, balancing mechanics, configuration system, specialized farmlands, diagnostic tools, and gameplay features.

Special thanks to:

- **BluSunrize** and the Immersive Engineering contributors.
- **BlakeBr0** and the Mystical Agriculture and Mystical Agradditions contributors.
- **DragonBlak**, for the inspiration provided by Mystical Engineering.
- The Minecraft modding community, whose earlier compatibility projects helped establish and expand these integrations over the years.

Existing copyright and license notices are preserved where applicable.

## License

Source code is distributed under the [MIT License](LICENSE), retaining the original attribution and copyright notices.

Copyright © 2025 DragonBlak and © 2026 Brenno Coelho (DonCoelho).

Third-party intellectual property remains subject to its respective rights and terms. See the [Minecraft EULA](https://www.minecraft.net/en-us/eula) and [Minecraft Usage Guidelines](https://www.minecraft.net/en-us/usage-guidelines).
