# Changelog

Notable changes to Mystical Cloched Seeds are documented here.

## [1.2.0]

**Configurable cultivation, industrial batch production, custom progression, and recipe diagnostics.**

### Added

- Common configuration for Mystical crop growth time, secondary seed chances, Fertilized Essence chances, and base essence output for each crop tier.
- Intensive Cultivation: up to 54 Garden Cloche recipes for wheat, carrots, potatoes, beetroot, pumpkins, melons, torchflowers, pitcher plants and Industrial Hemp on Essence Farmlands.
- Configurable batch production: by default, each farmland tier adds one equivalent original harvest and 10% theoretical throughput, with longer growth cycles and larger harvests.
- Scaled secondary drops, converting expected output into guaranteed items and a fractional chance for one extra item.
- `/mcsdebug` commands for loaded chunks, individual Cloches, recipe catalog summaries, recipe IDs, Mystical crop tiers, regular crops and overlapping recipes.
- Optional automatic recipe diagnostics at startup and datapack reload (disabled by default).
- Under Glass and Awakened Earth advancements, plus a custom advancement tab background.
- Epic rarity and localized English/Portuguese tooltips for Cruxed Farmlands.
- Unit tests for the Intensive Cultivation balance and expected secondary outputs.

### Changed

- MCS rebuilds managed Mystical crop recipes at server startup and global datapack reload, using the active configuration.
- Essence output overrides are enabled by default and can be disabled to preserve loaded recipe essence outputs.
- Regular crop recipes are derived from loaded IE originals without replacing them. Unsupported or oversized recipe variants are skipped with diagnostic warnings.
- Secondary MA seeds respect the MA setting; Dirt and Tier 6 crops remain excluded from secondary MA seed production.
- Preserved optional Mystical Agradditions integration and specialized Cruxed Farmland behavior.

### Fixed

- Invalidate stale Garden Cloche recipe hints after recipe reloads in the supported IE version.
- Correctly rebuild managed recipe outputs and growth times without repeatedly applying multipliers to generated regular recipes.

### Compatibility and testing

- Minecraft 1.21.1 / NeoForge 21.1.240; Immersive Engineering 12.4.2-194, Mystical Agriculture 8.0.16, Cucumber 8.0.12 and optional Mystical Agradditions 8.0.14 in the development environment.
- Dedicated-server synchronization, extreme configuration values and newer MA growth restrictions such as `requiresEffectiveFarmland = true` remain unverified.
- Recipe conflicts are reported, not automatically resolved; do not install alongside Mystical Engineering.

## [1.1.0-beta.1] - 2026-11-20

**Tier 6 crops, Cruxed Farmlands, and fully optional Mystical Agradditions integration.**

### Added

- Six original **Cruxed Farmland** blocks: Nether Star, Dragon Egg, Gaia Spirit, Awakened Draconium, Neutronium, and Nitro Crystal.
- Six Garden Cloche recipes for the corresponding Tier 6 crops, each requiring its matching Cruxed Farmland.
- Awakening Altar recipes for all six Cruxed Farmlands, using the corresponding Crux, Supremium Farmland, and Insanium Essence.
- Support for growing matching Tier 6 crops naturally on Cruxed Farmland without a separate Crux block beneath them.
- Block models, textures, item representations, loot tables, and English/Portuguese translations for the new farmlands.
- Automated tests for conditional registration rules and optional recipe dependencies.

### Improved

- Mystical Agradditions is now **fully optional**: no Cruxed Farmland blocks, items, or Creative Tab are registered when it is absent.
- Individual optional integrations are activated only when their required mods are loaded: Botania, Draconic Evolution, Avaritia, and Powah.
- Awakening Altar and Garden Cloche recipes have matching mod-loading conditions.
- Centralized compatibility rules to reduce duplicate mappings and simplify future additions.
- Preserved original crop growth behavior when the matching Cruxed Farmland is not used.
- Added a Gradle development flag to run the client without Mystical Agradditions.

### Compatibility and testing

- Minecraft **1.21.1**, NeoForge **21.1.240+**.
- Immersive Engineering **12.4.2+** and Mystical Agriculture **8.0.16+** are required.
- Mystical Agradditions **8.0.14+** is optional.
- Validated builds and automated tests, including recipe integrity and conditional mod availability.
- Manually tested gameplay with and without Mystical Agradditions, including Tier 6 farmland functionality.

### Testing still recommended

- Dedicated-server loading and operation.
- Mystical Agriculture versions introducing `requiresEffectiveFarmland`, particularly when that setting is enabled.

This is a **beta pre-release**. Please report bugs and compatibility issues on the [issue tracker](https://github.com/brennocoelho/MysticalClochedSeeds/issues).

## [1.1.0-alpha.1] - 2026-11-16

**Initial optional Mystical Agradditions compatibility.**

### Added

- Optional Mystical Agradditions **8.0.14+** integration.
- **134 Garden Cloche recipes** supporting Insanium Farmland with existing Tier 1ÔÇô5 Mystical Agriculture crops.
- Original 16├ù16 Insanium Farmland texture for Garden Cloche rendering.
- Tier-aware growth calculations extended to Tier 6 farmland.

### Improved

- Conditional recipe loading when Mystical Agradditions is absent.
- NeoForge dependency metadata and compatibility documentation.
- Generated recipe resources included in the repository for reproducible builds.

### Limitation at release

Tier 6 seeds did not yet have dedicated Garden Cloche recipes. This is addressed by `1.1.0-beta.1`.

[1.1.0-alpha.1]: https://github.com/brennocoelho/MysticalClochedSeeds/releases/tag/v1.1.0-alpha.1
