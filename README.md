# Keep But Penalty

<p align="center">
  <img src="docs/artwork/icon.png" alt="Keep But Penalty" width="128" height="128" />
</p>

**Keep your items when you die without making death free.**

**Keep But Penalty** preserves player inventories on death (without changing your world's `keepInventory` gamerule) and replaces frustrating item-recovery runs with configurable experience loss, gear durability wear, hunger preservation, and optional respawn weakness.

![Respawn Penalty Summary](docs/screenshots/01-respawn-penalty.png)

## What Happens on Death

- **Keep your gear, leave world gamerules intact**: Players keep their inventory, armor, offhand, and accessories on death while your world's `keepInventory` gamerule stays untouched.
- **Configurable XP loss**: Keep a set percentage of total experience (default `75%`, losing `25%`; set `100%` to disable). Experience is recalculated cleanly on respawn without triggering XP orb sounds or Mending repairs.
- **Equipment durability wear**: Deducts a percentage of max durability (default `10%`; set `0%` to disable) across 4 clean slot groups: **Equipped** (armor & hands, on), **Accessories** (auto-detects **Curios**, **Trinkets**, and **Accessories**, on), **Hotbar** (off), and **Inventory** (off).
  - **Won't shatter your gear by default**: With `allowBreak = false` (default), death wear stops at `1` durability so penalties never destroy an item outright. If you opt into `allowBreak = true`, items reaching `0` break normally (and respect anti-break mods like *Keep My Sword*). Vanilla Elytra always stops at its `1`-durability broken-wing state.
  - **Item & tag exclusions**: Add any item or tag to the `#keep_but_penalty:excluded` datapack item tag (Tinkers' Construct, Tetra, and SlashBlade tools are excluded by default).
- **No dying to refill hunger**: Preserves below-full hunger across death with a configurable floor (`minRespawnFoodLevel = 6`, 3 drumsticks; set `20` to disable), preventing both free hunger resets and endless starvation loops.
- **Optional progressive respawn weakness & actionbar summary**: Optionally apply Weakness I on respawn with fixed or consecutive-death progressive durations (`respawnDebuffDurationsSecondsByDeath`, e.g. `[0, 30, 60, 120]`, with `respawnDebuffStreakResetSeconds = 600`) and show a brief actionbar summary of what the death cost you.

![Config Screen](docs/screenshots/02-config-screen.png)

## Configuration

All 13 options are available 1:1 in-game via **Mod Menu** (Fabric) or **Mods → Config** (Forge / NeoForge), or in `config/keep_but_penalty.toml`:

```toml
[death]
keepInventory = true
skipOnPvp = false
experienceKeepRatio = 0.75
minRespawnFoodLevel = 6
respawnDebuffDurationsSecondsByDeath = []
respawnDebuffStreakResetSeconds = 600
showRespawnSummary = true

[durability]
durabilityPercent = 0.1
allowBreak = false
damageEquipped = true
damageAccessories = true
damageHotbar = false
damageInventory = false
```
