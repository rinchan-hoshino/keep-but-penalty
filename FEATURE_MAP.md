# Keep But Penalty — Feature Map (2.1.1)

## Architecture Overview

Keep But Penalty 2.1.1 is a zero-dependency multi-loader mod sharing a single `common` codebase across 12 targets (`1.20.1` Fabric/Forge, `1.21.1` Fabric/NeoForge, `26.1.2` Fabric/NeoForge, `26.2` Fabric/NeoForge, `26.3` Fabric/NeoForge, `26.4.1` Fabric/NeoForge) using thin version bridges (`v120`, `v121`, `v26` + `v26_1`/`v26_4`).

```
common/src/main/java/dev/rinchan/keepbutpenalty/
├── KeepButPenalty.java                  # Death & respawn orchestration, summary builder
├── config/
│   ├── SimpleToml.java                  # Zero-dependency sectioned TOML parser & writer
│   └── KeepButPenaltyConfig.java        # 13-option schema (1:1 with GUI), hot save, automatic 2.0.x / 1.x migration
├── policy/
│   ├── ExperiencePenaltyPolicy.java     # Exact forward & inverse vanilla XP math
│   ├── DurabilityPenaltyPolicy.java     # Vanilla-decoupled percentage durability & break evaluation
│   ├── HungerPenaltyPolicy.java         # Anti-suicide hunger floor & saturation clamping
│   └── DeathStreakPolicy.java           # Consecutive death streak state machine & progressive duration schedule
├── state/
│   ├── KeepInventoryProjection.java     # Reentrant ThreadLocal keepInventory scope
│   ├── PendingRespawnState.java         # Death-to-respawn penalty snapshot
│   └── PlayerPenaltyAccess.java         # ServerPlayer death-streak & pending-respawn accessor interface
├── compat/
│   └── AccessoryCompat.java             # Unified reflection bridge for Curios, Trinkets, and Accessories
└── mixin/
    └── ServerPlayerMixin.java           # Pure Sponge Mixin hooks on die() & restoreFrom()
```

## Version-Specific Bridges (`common/src/{v120,v121,v26}/`)

| Component | `v120` (1.20.1) | `v121` (1.21.1) | `v26` (26.1.2 / 26.2 / 26.3 / 26.4.1) |
| :--- | :--- | :--- | :--- |
| `VersionBridge` | `ResourceLocation`, `#keep_but_penalty:excluded` tag, 3-arg `hurtAndBreak`, `MOB_EFFECT.get` | `ResourceLocation`, `#keep_but_penalty:excluded` tag, `hurtAndBreak(int, LivingEntity/ServerLevel, ...)`, `MOB_EFFECT.getHolder` | `Identifier`, `#keep_but_penalty:excluded` tag, `hurtAndBreak(int, LivingEntity/ServerLevel, ...)`, `MOB_EFFECT.get` |
| `GameRulesMixin` | `GameRules.getBoolean` (`RULE_KEEPINVENTORY`) | `GameRules.getBoolean` (`RULE_KEEPINVENTORY`) | `GameRules.get` (`KEEP_INVENTORY`) |
| `DeathStreakPersistenceMixin` | `CompoundTag` | `CompoundTag` | `ValueOutput` / `ValueInput` |
| `PlayerListMixin` | 2-arg `respawn(ServerPlayer, boolean)` | 3-arg `respawn(ServerPlayer, boolean, RemovalReason)` | 3-arg `respawn(ServerPlayer, boolean, RemovalReason)` |
| `KeepButPenaltyConfigScreen` | `GuiGraphics` + `renderBackground(graphics)` | `GuiGraphics` | `GuiGraphicsExtractor` + `VersionedScreen` (`v26_1` 4-arg / `v26_4` 1-arg `extractRenderState`) |
| Datapack Exclusion Tag | `data/keep_but_penalty/tags/items/excluded.json` | `data/keep_but_penalty/tags/item/excluded.json` | `data/keep_but_penalty/tags/item/excluded.json` |

## Loader Entrypoints

- **Fabric** (`fabric/`): `KeepButPenaltyFabric` (`ModInitializer`), `client.KeepButPenaltyModMenu` (`ModMenuApi` via compile-only stub).
- **Forge** (`forge/`): `KeepButPenaltyForge` (`@Mod`), `client.KeepButPenaltyForgeClient` (`ConfigScreenHandler.ConfigScreenFactory`).
- **NeoForge** (`neoforge/`): `KeepButPenaltyNeoForge` (`@Mod`), `client.KeepButPenaltyNeoForgeClient` (`@Mod(dist = Dist.CLIENT)`, `IConfigScreenFactory`).

## Configuration & Invariants (13 Options, 1:1 TOML ↔ GUI)

- **`[death]` (7 options)**: `keepInventory` (`true`), `skipOnPvp` (`false`), `experienceKeepRatio` (`0.75`, `1.0` = off), `minRespawnFoodLevel` (`6`, `20` = off / vanilla refill), `respawnDebuffDurationsSecondsByDeath` (`[]` = off; non-empty applies Weakness I by consecutive death, `0` skips that death, GUI presets: Off / 30s / 60s / Streak `[0, 30, 60, 120]` + preserves custom sequences), `respawnDebuffStreakResetSeconds` (`600`, `60..86400`), `showRespawnSummary` (`true`).
- **`[durability]` (6 options)**: `durabilityPercent` (`0.10`, `0.0` = off), `allowBreak` (`false`), `damageEquipped` (`true`, armor + main-hand + off-hand), `damageAccessories` (`true`, auto-detects Curios / Trinkets / Accessories), `damageHotbar` (`false`), `damageInventory` (`false`).
- **Item Exclusions**: Managed natively via the `#keep_but_penalty:excluded` datapack item tag (includes optional entries for `#tconstruct:modifiable`, `#tetra:modular_items`, and `#slashblade:swords`).
- **Experience Penalty**: Exact mathematical inverse guarantees `totalExperience(level, progress) == remainingXp` with zero calls to `giveExperiencePoints`.
- **Durability Penalty**:
  - Percentage of max durability: `max(1, round(maxDamage * durabilityPercent))` when `durabilityPercent > 0`.
  - Elytra always caps at `maxDamage - 1`.
  - `allowBreak = false`: caps at `maxDamage - 1`.
  - `allowBreak = true`: skips stacks already `>= maxDamage`; sets `maxDamage - 1` then invokes standard `ItemStack.hurtAndBreak(max(1, maxDamage * 16), ...)`.
- **Hunger Preservation**: Applies when `minRespawnFoodLevel < 20` and pre-death `foodLevel < 20`; restores `max(minRespawnFoodLevel, beforeFood)` and `min(beforeSaturation, newFood)`.
- **Automatic Migration**: Startup transparently migrates both 2.0.x `keep_but_penalty.toml` (rewriting clean 2.1.0 keys) and 1.x `keep_but_penalty-common.toml` (`enableExperiencePenalty=false` → `experienceKeepRatio=1.0`, `preserveHungerOnDeath=false` → `minRespawnFoodLevel=20`, `enableDurabilityPenalty=false` → `durabilityPercent=0.0`, `FLAT`/`durabilityLoss` → `clamp(round(flat/800, 2), 0.01, 1.0)`, slot & accessory merges, verbatim `respawnDebuffDurationsSecondsByDeath` preservation or legacy `respawnDebuffs` → `[duration]` migration).

## Verification Gates

Enable the local `pre-push` hook and run the complete verification suite (native with JDK 17/21/25, or reproducible container via `Dockerfile.verify`):

```bash
./scripts/setup-hooks.sh
./scripts/verify.sh [--container]
```

| Gate | Implementation | Command |
| :--- | :--- | :--- |
| **1. Packaged-JAR Real Runtime E2E** | `neoforge/src/e2e/.../KeepButPenaltyGameTests.java` (loads real built `keep_but_penalty-neoforge-*.jar` from `mods/` into Minecraft `1.21.1` `gameTestServer`: `ServerPlayer.die()` → `PlayerList.respawn()`, inventory retention, `-10%` durability & `allowBreak=false` 1-durability floor, `-25%` exact XP, anti-suicide hunger floor `6`, progressive consecutive-death Weakness I `[0, 30, 60, 120]`, Totem of Undying & cancelled `LivingDeathEvent` zero-penalty, hotbar/inventory dedup boundaries) + `ConfigScreenLifecycleTest.java` | `python3 scripts/verify-e2e.py` (or `./gradlew :neoforge:check -Pminecraft_version=1.21.1 -Ploader=neoforge`) |
| **2. Property Invariant Fuzzing** | `common/src/test/.../PenaltyInvariantsPropertyTest.java` (fixed-seed `2,000` iterations per property across XP 0..200 inverse/retention, percentage durability `allowBreak=false/true` & Elytra, hunger floor/saturation, death-streak monotonic schedules, and legacy-to-2.1.0 config migration & clamping) | `./gradlew :neoforge:test --tests '*PropertyTest' -Pminecraft_version=1.21.1 -Ploader=neoforge` |
| **3. Architecture Guardrails** | `common/src/test/.../ArchitectureContractTest.java` + `scripts/build-matrix.py` (Dedicated Server client-class isolation, Mixin bidirectional closure `mixins.json` ↔ bytecode & `@Mixin` sources, `*.refmap.json` ↔ `*.mixins.json` consistency, clean package redline: zero `rinlib`, zero `com/terraformersmc/modmenu` stub leakage across all 12 JARs) | `./gradlew :neoforge:test --tests '*ArchitectureContractTest' -Pminecraft_version=1.21.1 -Ploader=neoforge` & `python3 scripts/build-matrix.py` |
