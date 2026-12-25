# Changelog

All notable changes to **Keep But Penalty** are documented in this file.

## [2.1.1] - 2026-12-26

### Added
- **Minecraft `26.4.1` support**: Updated the `26.4` profiles to `26.4.1` for Fabric (`0.20.1`) and NeoForge (`26.4.1.5-beta`).

## [2.1.0] - 2026-12-19

### Changed
- **Streamlined 13-option configuration (1:1 TOML ↔ Config Screen)**: Reduced configuration from 24 keys (14 in GUI) to 13 clean options with complete 1:1 parity between `config/keep_but_penalty.toml` and `KeepButPenaltyConfigScreen` across all 12 targets:
  - Removed redundant master switches (`enableExperiencePenalty`, `preserveHungerOnDeath`, `enableDurabilityPenalty`); sentinel values (`experienceKeepRatio = 1.0`, `minRespawnFoodLevel = 20`, `durabilityPercent = 0.0`) disable each penalty directly.
  - Unified `damageCurios`, `damageTrinkets`, and `damageAccessories` into a single `damageAccessories` toggle; `AccessoryCompat` now inspects all loaded accessory frameworks through one unified entrypoint and uses vanilla `Container` directly (fixing intermediary-obfuscation reflection issues on Fabric 1.20.1/1.21.1) with one-time warning logs instead of silent `Throwable` catches.
  - Merged `damageArmor`, `damageMainHand`, and `damageOffHand` into `damageEquipped`, leaving 4 intuitive slot toggles (`damageEquipped`, `damageAccessories`, `damageHotbar`, `damageInventory`).
  - Simplified durability loss to percentage-only (`durabilityPercent`), removing `penaltyMode` and `durabilityFlat`.
  - Streamlined respawn debuffs by removing the redundant `respawnDebuffs` string list while keeping `respawnDebuffDurationsSecondsByDeath` (Weakness I progressive schedule, e.g. `[0, 30, 60, 120]`, exposed in GUI with presets + custom preservation) and `respawnDebuffStreakResetSeconds` (`60..86400`).
  - Moved item exclusions into the native `#keep_but_penalty:excluded` datapack item tag (with built-in optional entries for Tinkers' Construct, Tetra, and SlashBlade).
- **Automatic migration**: Existing `2.0.x` `keep_but_penalty.toml` and `1.x` `keep_but_penalty-common.toml` files migrate automatically on startup and rewrite to the clean `2.1.0` schema (preserving `respawnDebuffDurationsSecondsByDeath` verbatim, migrating legacy `respawnDebuffs` to `[duration]`, and converting `FLAT` → `durabilityPercent` proportionally).
- **Localization**: Updated `en_us`, `zh_cn`, `zh_tw`, and `ja_jp` translations and removed all orphaned keys.

## [2.0.6] - 2026-12-12

### Added
- **Minecraft `26.4` support**: Added `26.4` profiles for Fabric (`0.20.1`) and NeoForge (`26.4.0.21-beta`), expanding the build matrix to 12 targets (`1.20.1` Fabric/Forge, `1.21.1` / `26.1.2` / `26.2` / `26.3` / `26.4` Fabric/NeoForge).
- **26.4 screen bridge**: Added thin `VersionedScreen` adapters (`v26_1` vs `v26_4`) for the single-argument `Screen.extractRenderState(GuiGraphicsExtractor)` signature introduced in Minecraft `26.4`.

### Changed
- **Build & guardrail hygiene**: Upgraded Gradle wrapper (`9.9.4`), `fabric-loom` (`1.20.1`), and `net.neoforged.moddev` (`2.0.150`); replaced version-string hardcodes with generic `mcAtLeast(major, minor)` checks; added permanent `*.refmap.json` ↔ `*.mixins.json` consistency guardrails in `scripts/build-matrix.py` and `ArchitectureContractTest`.

## [2.0.5] - 2026-11-28

### Changed
- **Split hotbar & main inventory durability toggles (`damageHotbar`, `damageInventory`)**: Separated `durability.damageHotbar` (hotbar slots `0–8`) and `durability.damageInventory` (main inventory slots `9–35`, excluding the hotbar) into two independent options, both **disabled (`false`) by default**. By default, only equipped armor, active main-hand, off-hand, and accessory slots receive durability wear; opt in independently via `config/keep_but_penalty.toml` or the in-game Config Screen across all versions (`1.20.1`, `1.21.1`, `26.x`). `IdentityHashMap` deduplication guarantees the active main-hand item is never penalized twice when both `damageMainHand` and `damageHotbar` are enabled.

## [2.0.4] - 2026-11-28

### Added
- **Inventory & hotbar durability penalty (`damageInventory`)**: Added `durability.damageInventory` (default `true`) and an in-game config toggle across all versions (`1.20.1`, `1.21.1`, `26.x`). Damageable tools and weapons carried in the hotbar or main inventory now receive the same death durability penalty even when not actively held in hand, with `IdentityHashMap` deduplication ensuring no item is ever penalized twice. Existing configs lacking `damageInventory` default to `true`; set `damageInventory = false` to restore equipped-only behavior.

## [2.0.3] - 2026-11-21

### Fixed
- **1.20.1 Forge `pack.mcmeta` fix**: Added `pack.mcmeta` (`pack_format: 15`) to the Forge template resources to eliminate the `ResourcePackInfo` startup warning on Minecraft `1.20.1` Forge without affecting other targets.

### Added
- **Minecraft `26.3` support**: Added `26.3` profiles for Fabric and NeoForge, expanding the build matrix to 10 targets.
- **Verification**: Enforced `pack.mcmeta` JAR audit assertions and validated all 10 targets across the full verification suite.

## [2.0.2] - 2026-11-20

### Fixed
- **Dedicated Server isolation**: Moved client-only config screen registration and client lifecycle classes into dedicated client packages (`KeepButPenaltyForgeClient`, `KeepButPenaltyNeoForgeClient`, `KeepButPenaltyModMenu`) so dedicated servers never load client GUI classes.
- **Verification**: Validated across the 8-target build matrix, JUnit/Property tests, packaged-JAR architecture contracts, and real Minecraft 1.21.1 NeoForge GameTest E2E.

## [2.0.1] - 2026-11-20

### Changed
- **Safer default for `allowBreak`**: Changed the default value of `durability.allowBreak` from `true` to `false` so items are clamped to at least 1 durability remaining by default instead of breaking on death. Setting `allowBreak = true` continues to invoke standard vanilla `ItemStack.hurtAndBreak(...)` (or delegate to anti-break mods).

## [2.0.0] - 2026-11-20

### Added
- **Multi-loader 8-target support**: Full support for **Fabric**, **Forge**, and **NeoForge** across Minecraft `1.20.1`, `1.21.1`, `26.1.2`, and `26.2` with zero external library dependencies.
- **Zero-dependency TOML config**: Built-in `SimpleToml` configuration at `config/keep_but_penalty.toml` with instant hot-reload.
- **Out-of-the-box balanced defaults**: Experience penalty (keep 75%, lose 25%), percentage-based durability penalty (10% of max durability), and anti-suicide hunger preservation (`minRespawnFoodLevel = 6`) are enabled by default.
- **Anti-suicide hunger preservation**: Preserves below-full hunger and clamped saturation across death with a configurable safety floor (`preserveHungerOnDeath`, `minRespawnFoodLevel`).
- **PvP exemption**: Added `skipOnPvp` to optionally skip penalties when killed by another player.
- **Percentage & Flat durability modes**: Added `penaltyMode` (`PERCENT_MAX` / `FLAT`), `durabilityPercent`, `durabilityFlat`, and `excludedItems` supporting item IDs and `#tags` (with built-in `#keep_but_penalty:excluded` datapack tag and default exemptions for Tinkers' Construct, Tetra, and SlashBlade).
- **Trinkets support & reflection-based accessory compat**: Added optional `Trinkets` support alongside `Curios` and `Accessories` via zero-dependency reflection.
- **Respawn Actionbar summary**: Shows a concise summary of actual death costs on respawn (`showRespawnSummary`).
- **Native in-game Config Screen**: Added zero-dependency `KeepButPenaltyConfigScreen` wired to Mod Menu (Fabric), `ConfigScreenHandler` (Forge), and `IConfigScreenFactory` (NeoForge).
- **4-language localization**: Complete `en_us`, `zh_cn`, `zh_tw`, and `ja_jp` translations.
- **New 64×64 pixel-art icon**: Original armored ward badge artwork (`scripts/draw_icon.py`).

### Changed
- **Exact vanilla experience math**: Rewrote experience retention to directly compute and assign `experienceLevel`, `experienceProgress`, and `totalExperience` instead of calling `giveExperiencePoints`, eliminating unintended XP pickup events and Mending side effects.
- **Vanilla-decoupled durability breaking protocol**: When `allowBreak = true` and durability loss reaches `maxDamage`, items now trigger standard vanilla `ItemStack.hurtAndBreak(...)` (while Elytra stops at `maxDamage - 1`, and already-broken items `damage >= maxDamage` are left untouched).

## [1.1.2] - 2026-04-01
- Gated durability penalty boundaries with unit tests.
- Required end-to-end keep inventory projection during death and respawn.

## [1.1.0] - 2026-03-15
- Added progressive respawn debuffs with consecutive death streak persistence in player NBT.

## [1.0.0] - 2026-02-01
- Stabilized death-scoped `keepInventory` projection without mutating world gamerules.
