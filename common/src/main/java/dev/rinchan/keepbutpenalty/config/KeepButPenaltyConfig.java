package dev.rinchan.keepbutpenalty.config;

import dev.rinchan.keepbutpenalty.KeepButPenalty;
import dev.rinchan.keepbutpenalty.policy.DeathStreakPolicy;
import dev.rinchan.keepbutpenalty.policy.DurabilityPenaltyPolicy;
import dev.rinchan.keepbutpenalty.policy.ExperiencePenaltyPolicy;
import dev.rinchan.keepbutpenalty.policy.HungerPenaltyPolicy;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Zero-dependency TOML configuration for Keep But Penalty 2.1.0.
 * Stored at config/keep_but_penalty.toml with 1:1 parity with KeepButPenaltyConfigScreen (13 options);
 * automatically migrates 2.0.x keys and legacy config/keep_but_penalty-common.toml on startup.
 */
public final class KeepButPenaltyConfig {
    private static final System.Logger LOGGER = System.getLogger(KeepButPenalty.MOD_ID);

    public static final String FILE_NAME = "keep_but_penalty.toml";
    public static final String LEGACY_FILE_NAME = "keep_but_penalty-common.toml";
    public static final int MIN_STREAK_RESET_SECONDS = 60;
    public static final int MAX_STREAK_RESET_SECONDS = DeathStreakPolicy.MAX_DURATION_SECONDS;
    public static final List<Integer> PRESET_OFF = List.of();
    public static final List<Integer> PRESET_FIXED_30 = List.of(30);
    public static final List<Integer> PRESET_FIXED_60 = List.of(60);
    public static final List<Integer> PRESET_STREAK = List.of(0, 30, 60, 120);
    private static final double FLAT_MIGRATION_REFERENCE_DURABILITY = 800.0D;

    private static final Set<String> LEGACY_KEYS = Set.of(
            "enableExperiencePenalty",
            "preserveHungerOnDeath",
            "respawnDebuffs",
            "respawnDebuffSeconds",
            "enableDurabilityPenalty",
            "penaltyMode",
            "durabilityFlat",
            "durabilityLoss",
            "allowZeroDurability",
            "damageArmor",
            "damageMainHand",
            "damageOffHand",
            "damageCurios",
            "damageTrinkets",
            "excludedItems"
    );

    private static final Set<String> DEFAULT_LEGACY_EXCLUDED_ITEMS = Set.of(
            "#keep_but_penalty:excluded",
            "#tconstruct:modifiable",
            "#tetra:modular_items",
            "#slashblade:swords"
    );

    private static volatile KeepButPenaltyConfig current = defaults();
    private static volatile Path configPath;

    // [death] (7 options)
    private final boolean keepInventory;
    private final boolean skipOnPvp;
    private final double experienceKeepRatio;
    private final int minRespawnFoodLevel;
    private final List<Integer> respawnDebuffDurationsSecondsByDeath;
    private final int respawnDebuffStreakResetSeconds;
    private final boolean showRespawnSummary;

    // [durability] (6 options)
    private final double durabilityPercent;
    private final boolean allowBreak;
    private final boolean damageEquipped;
    private final boolean damageAccessories;
    private final boolean damageHotbar;
    private final boolean damageInventory;

    public KeepButPenaltyConfig(
            boolean keepInventory,
            boolean skipOnPvp,
            double experienceKeepRatio,
            int minRespawnFoodLevel,
            List<Integer> respawnDebuffDurationsSecondsByDeath,
            int respawnDebuffStreakResetSeconds,
            boolean showRespawnSummary,
            double durabilityPercent,
            boolean allowBreak,
            boolean damageEquipped,
            boolean damageAccessories,
            boolean damageHotbar,
            boolean damageInventory
    ) {
        this.keepInventory = keepInventory;
        this.skipOnPvp = skipOnPvp;
        this.experienceKeepRatio = ExperiencePenaltyPolicy.clampRatio(experienceKeepRatio);
        this.minRespawnFoodLevel = HungerPenaltyPolicy.clampFoodLevel(minRespawnFoodLevel);
        this.respawnDebuffDurationsSecondsByDeath = sanitizeDurations(respawnDebuffDurationsSecondsByDeath);
        this.respawnDebuffStreakResetSeconds = clampStreakResetSeconds(respawnDebuffStreakResetSeconds);
        this.showRespawnSummary = showRespawnSummary;

        this.durabilityPercent = DurabilityPenaltyPolicy.clampPercent(durabilityPercent);
        this.allowBreak = allowBreak;
        this.damageEquipped = damageEquipped;
        this.damageAccessories = damageAccessories;
        this.damageHotbar = damageHotbar;
        this.damageInventory = damageInventory;
    }

    public static KeepButPenaltyConfig defaults() {
        return new KeepButPenaltyConfig(
                true,
                false,
                0.75D,
                6,
                PRESET_OFF,
                600,
                true,
                0.10D,
                false,
                true,
                true,
                false,
                false
        );
    }

    public static KeepButPenaltyConfig get() {
        return current;
    }

    public static void setForTests(KeepButPenaltyConfig config) {
        current = config == null ? defaults() : config;
    }

    public static KeepButPenaltyConfig load(Path configDir) {
        Path primary = configDir.resolve(FILE_NAME);
        Path legacy = configDir.resolve(LEGACY_FILE_NAME);
        configPath = primary;

        KeepButPenaltyConfig loaded;
        if (Files.isRegularFile(primary)) {
            ParseOutcome outcome = readFile(primary, false);
            loaded = outcome.config();
            if (outcome.migrated()) {
                writeFile(primary, loaded);
            }
        } else if (Files.isRegularFile(legacy)) {
            loaded = readFile(legacy, true).config();
            writeFile(primary, loaded);
        } else {
            loaded = defaults();
            writeFile(primary, loaded);
        }

        current = loaded;
        return loaded;
    }

    public static void updateAndSave(KeepButPenaltyConfig updated) {
        KeepButPenaltyConfig clean = updated == null ? defaults() : updated;
        current = clean;
        Path path = configPath;
        if (path != null) {
            writeFile(path, clean);
        }
    }

    public static KeepButPenaltyConfig parse(String content, boolean migratingFromLegacy) {
        return parseInternal(content, migratingFromLegacy).config();
    }

    /**
     * Maps legacy fixed-point durability loss (e.g. old default 80) to a bounded percentage
     * so migrated FLAT configs never silently disable durability wear.
     */
    public static double migrateFlatToPercent(int flatPoints) {
        if (flatPoints <= 0) {
            return 0.0D;
        }
        double rounded = Math.round((flatPoints / FLAT_MIGRATION_REFERENCE_DURABILITY) * 100.0D) / 100.0D;
        return Math.max(0.01D, Math.min(1.0D, rounded));
    }

    public static int clampStreakResetSeconds(int seconds) {
        return Math.max(MIN_STREAK_RESET_SECONDS, Math.min(MAX_STREAK_RESET_SECONDS, seconds));
    }

    private record ParseOutcome(KeepButPenaltyConfig config, boolean migrated) {}

    private static ParseOutcome parseInternal(String content, boolean migratingFromLegacy) {
        Map<String, Object> raw = SimpleToml.parse(content);
        KeepButPenaltyConfig d = defaults();
        boolean hasLegacy = migratingFromLegacy || containsLegacyKey(raw);

        boolean keepInv = readBool(raw, "death.keepInventory", "keepInventory", d.keepInventory);
        boolean skipPvp = readBool(raw, "death.skipOnPvp", "skipOnPvp", d.skipOnPvp);

        // Migrate enableExperiencePenalty=false -> experienceKeepRatio=1.0
        boolean enableXp = readBool(raw, "death.enableExperiencePenalty", "enableExperiencePenalty", true);
        double xpRatio = enableXp
                ? readDouble(raw, "death.experienceKeepRatio", "experienceKeepRatio", d.experienceKeepRatio)
                : 1.0D;

        // Migrate preserveHungerOnDeath=false -> minRespawnFoodLevel=20 (disabled)
        boolean preserveHunger = readBool(raw, "death.preserveHungerOnDeath", "preserveHungerOnDeath", true);
        int minFood = preserveHunger
                ? readInt(raw, "death.minRespawnFoodLevel", "minRespawnFoodLevel", d.minRespawnFoodLevel)
                : HungerPenaltyPolicy.MAX_FOOD_LEVEL;

        // Preserve respawnDebuffDurationsSecondsByDeath verbatim; if absent/empty, migrate legacy respawnDebuffs
        List<Integer> durations = readIntList(
                raw,
                "death.respawnDebuffDurationsSecondsByDeath",
                "respawnDebuffDurationsSecondsByDeath",
                List.of());
        if (durations.isEmpty()) {
            durations = migrateLegacyDebuffDurations(raw);
        }
        int streakReset = readInt(
                raw,
                "death.respawnDebuffStreakResetSeconds",
                "respawnDebuffStreakResetSeconds",
                d.respawnDebuffStreakResetSeconds);

        boolean showSummary = readBool(raw, "death.showRespawnSummary", "showRespawnSummary", d.showRespawnSummary);

        // Migrate enableDurabilityPenalty / penaltyMode / durabilityFlat / durabilityLoss -> durabilityPercent
        boolean enableDurability = readBool(raw, "durability.enableDurabilityPenalty", "enableDurabilityPenalty", true);
        double durPercent;
        if (!enableDurability) {
            durPercent = 0.0D;
        } else {
            String rawMode = readString(raw, "durability.penaltyMode", "penaltyMode", null);
            boolean explicitFlat = rawMode != null && "FLAT".equalsIgnoreCase(rawMode.trim());
            boolean legacyFlat = migratingFromLegacy
                    && !hasKey(raw, "durability.durabilityPercent", "durabilityPercent")
                    && hasKey(raw, "durability.durabilityLoss", "durabilityLoss");
            if (explicitFlat || legacyFlat) {
                int flat = readInt(raw, "durability.durabilityFlat", "durabilityFlat",
                        readInt(raw, "durability.durabilityLoss", "durabilityLoss", 80));
                durPercent = migrateFlatToPercent(flat);
                LOGGER.log(System.Logger.Level.INFO,
                        "Migrated legacy flat durability loss (" + flat + ") to durabilityPercent=" + formatDouble(durPercent));
            } else {
                durPercent = readDouble(raw, "durability.durabilityPercent", "durabilityPercent", d.durabilityPercent);
            }
        }

        boolean allowBreakVal = hasKey(raw, "durability.allowBreak", "allowBreak")
                ? readBool(raw, "durability.allowBreak", "allowBreak", d.allowBreak)
                : readBool(raw, "durability.allowZeroDurability", "allowZeroDurability", d.allowBreak);

        // Migrate damageArmor / damageMainHand / damageOffHand -> damageEquipped
        boolean dmgEquipped;
        if (hasKey(raw, "durability.damageEquipped", "damageEquipped")) {
            dmgEquipped = readBool(raw, "durability.damageEquipped", "damageEquipped", d.damageEquipped);
        } else {
            dmgEquipped = readAnyPresentBool(raw, d.damageEquipped,
                    "durability.damageArmor", "damageArmor",
                    "durability.damageMainHand", "damageMainHand",
                    "durability.damageOffHand", "damageOffHand");
        }

        // Migrate damageCurios / damageTrinkets / damageAccessories -> unified damageAccessories
        boolean dmgAccessories;
        if (hasKey(raw, "durability.damageCurios", "damageCurios")
                || hasKey(raw, "durability.damageTrinkets", "damageTrinkets")) {
            dmgAccessories = readAnyPresentBool(raw, d.damageAccessories,
                    "durability.damageCurios", "damageCurios",
                    "durability.damageTrinkets", "damageTrinkets",
                    "durability.damageAccessories", "damageAccessories");
        } else {
            dmgAccessories = readBool(raw, "durability.damageAccessories", "damageAccessories", d.damageAccessories);
        }

        boolean dmgHotbar = readBool(raw, "durability.damageHotbar", "damageHotbar", d.damageHotbar);
        boolean dmgInventory = readBool(raw, "durability.damageInventory", "damageInventory", d.damageInventory);

        logCustomExcludedItemsNote(raw);

        KeepButPenaltyConfig config = new KeepButPenaltyConfig(
                keepInv,
                skipPvp,
                xpRatio,
                minFood,
                durations,
                streakReset,
                showSummary,
                durPercent,
                allowBreakVal,
                dmgEquipped,
                dmgAccessories,
                dmgHotbar,
                dmgInventory
        );
        return new ParseOutcome(config, hasLegacy);
    }

    private static List<Integer> migrateLegacyDebuffDurations(Map<String, Object> raw) {
        if (hasKey(raw, "death.respawnDebuffSeconds", "respawnDebuffSeconds")) {
            int seconds = readInt(raw, "death.respawnDebuffSeconds", "respawnDebuffSeconds", 0);
            if (seconds > 0) {
                return List.of(Math.min(DeathStreakPolicy.MAX_DURATION_SECONDS, seconds));
            }
        }
        Object debuffsObj = getRaw(raw, "death.respawnDebuffs", "respawnDebuffs");
        if (!(debuffsObj instanceof List<?> debuffs) || debuffs.isEmpty()) {
            return List.of();
        }
        for (Object item : debuffs) {
            if (item == null) continue;
            String[] fields = item.toString().split(",", -1);
            if (fields.length >= 2) {
                int seconds = parsePositiveInt(fields[1]);
                if (seconds > 0) {
                    int clamped = Math.min(DeathStreakPolicy.MAX_DURATION_SECONDS, seconds);
                    LOGGER.log(System.Logger.Level.INFO,
                            "Migrated legacy respawnDebuffs entry to respawnDebuffDurationsSecondsByDeath=[" + clamped + "]");
                    return List.of(clamped);
                }
            }
        }
        return List.of();
    }

    private static void logCustomExcludedItemsNote(Map<String, Object> raw) {
        Object excludedObj = getRaw(raw, "durability.excludedItems", "excludedItems");
        if (!(excludedObj instanceof List<?> list)) return;
        for (Object item : list) {
            if (item == null) continue;
            String entry = item.toString().trim().toLowerCase(Locale.ROOT);
            if (!entry.isEmpty() && !DEFAULT_LEGACY_EXCLUDED_ITEMS.contains(entry)) {
                LOGGER.log(System.Logger.Level.INFO,
                        "Custom durability.excludedItems entries are now managed via the #keep_but_penalty:excluded item tag.");
                return;
            }
        }
    }

    private static boolean containsLegacyKey(Map<String, Object> raw) {
        for (String legacyKey : LEGACY_KEYS) {
            if (raw.containsKey(legacyKey)) {
                return true;
            }
        }
        return false;
    }

    private static boolean readAnyPresentBool(Map<String, Object> raw, boolean defaultVal, String... pairs) {
        boolean anyPresent = false;
        boolean anyTrue = false;
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            if (hasKey(raw, pairs[i], pairs[i + 1])) {
                anyPresent = true;
                if (readBool(raw, pairs[i], pairs[i + 1], false)) {
                    anyTrue = true;
                }
            }
        }
        return anyPresent ? anyTrue : defaultVal;
    }

    private static int parsePositiveInt(Object value) {
        if (value instanceof Number n) {
            return Math.max(0, n.intValue());
        }
        if (value instanceof String s) {
            try {
                return Math.max(0, Integer.parseInt(s.trim()));
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    private static List<Integer> sanitizeDurations(List<Integer> raw) {
        if (raw == null || raw.isEmpty()) return List.of();
        List<Integer> valid = new ArrayList<>(raw.size());
        for (Integer seconds : raw) {
            if (seconds != null && seconds >= 0 && seconds <= DeathStreakPolicy.MAX_DURATION_SECONDS) {
                valid.add(seconds);
            }
        }
        return Collections.unmodifiableList(valid);
    }

    public String toToml() {
        StringBuilder sb = new StringBuilder();
        sb.append("# Keep But Penalty 2.1.0 Configuration\n");
        sb.append("# All 13 options match the in-game Config Screen 1:1. Changes take effect immediately.\n");
        sb.append("# To exempt specific items from durability wear, add them to the #keep_but_penalty:excluded item tag.\n\n");

        sb.append("[death]\n");
        sb.append("# Project keepInventory=true during player death/respawn without changing the world gamerule.\n");
        sb.append("keepInventory = ").append(keepInventory).append('\n');
        sb.append("# Skip penalties when killed by another player (inventory is still kept if keepInventory = true).\n");
        sb.append("skipOnPvp = ").append(skipOnPvp).append('\n');
        sb.append("# Fraction of total experience kept after death (0.0 to 1.0; 1.0 disables XP penalty, default 0.75).\n");
        sb.append("experienceKeepRatio = ").append(formatDouble(experienceKeepRatio)).append('\n');
        sb.append("# Minimum food level restored on respawn (0 to 20; 20 restores vanilla full hunger, default 6).\n");
        sb.append("minRespawnFoodLevel = ").append(minRespawnFoodLevel).append('\n');
        sb.append("# Respawn Weakness I durations (seconds) by consecutive death ([] disables, 0 skips that death, e.g. [0, 30, 60, 120]).\n");
        sb.append("respawnDebuffDurationsSecondsByDeath = ").append(SimpleToml.formatIntArray(respawnDebuffDurationsSecondsByDeath)).append('\n');
        sb.append("# Seconds without dying before the consecutive-death streak resets (60 to 86400, default 600).\n");
        sb.append("respawnDebuffStreakResetSeconds = ").append(respawnDebuffStreakResetSeconds).append('\n');
        sb.append("# Show a concise Actionbar summary of death penalties after respawning.\n");
        sb.append("showRespawnSummary = ").append(showRespawnSummary).append("\n\n");

        sb.append("[durability]\n");
        sb.append("# Fraction of max durability removed on death (0.0 to 1.0; 0.0 disables durability penalty, default 0.10).\n");
        sb.append("durabilityPercent = ").append(formatDouble(durabilityPercent)).append('\n');
        sb.append("# Allow items reaching max damage to break via vanilla hurtAndBreak (false clamps at 1 durability left).\n");
        sb.append("allowBreak = ").append(allowBreak).append('\n');
        sb.append("# Apply durability penalty to equipped armor, main-hand, and off-hand items.\n");
        sb.append("damageEquipped = ").append(damageEquipped).append('\n');
        sb.append("# Apply durability penalty to equipped accessories (Curios / Trinkets / Accessories, auto-detected).\n");
        sb.append("damageAccessories = ").append(damageAccessories).append('\n');
        sb.append("# Apply durability penalty to damageable items in hotbar slots (0-8).\n");
        sb.append("damageHotbar = ").append(damageHotbar).append('\n');
        sb.append("# Apply durability penalty to damageable items in main inventory slots (9-35, excluding hotbar).\n");
        sb.append("damageInventory = ").append(damageInventory).append('\n');
        return sb.toString();
    }

    private static ParseOutcome readFile(Path path, boolean migratingFromLegacy) {
        try {
            String content = Files.readString(path, StandardCharsets.UTF_8);
            return parseInternal(content, migratingFromLegacy);
        } catch (IOException e) {
            LOGGER.log(System.Logger.Level.WARNING, "Failed to read config file " + path + "; using defaults.", e);
            return new ParseOutcome(defaults(), false);
        }
    }

    private static void writeFile(Path path, KeepButPenaltyConfig cfg) {
        try {
            Path parent = path.getParent();
            if (parent != null) Files.createDirectories(parent);
            Files.writeString(path, cfg.toToml(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.log(System.Logger.Level.WARNING, "Failed to write config file " + path, e);
        }
    }

    private static boolean hasKey(Map<String, Object> raw, String qualified, String fallback) {
        return raw.containsKey(qualified) || raw.containsKey(fallback);
    }

    private static Object getRaw(Map<String, Object> raw, String qualified, String fallback) {
        return raw.containsKey(qualified) ? raw.get(qualified) : raw.get(fallback);
    }

    private static boolean readBool(Map<String, Object> raw, String qualified, String fallback, boolean def) {
        Object val = getRaw(raw, qualified, fallback);
        if (val instanceof Boolean b) return b;
        if (val instanceof String s) {
            if ("true".equalsIgnoreCase(s)) return true;
            if ("false".equalsIgnoreCase(s)) return false;
        }
        return def;
    }

    private static int readInt(Map<String, Object> raw, String qualified, String fallback, int def) {
        Object val = getRaw(raw, qualified, fallback);
        if (val instanceof Number n) return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, n.longValue()));
        if (val instanceof String s) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException ignored) {
                return def;
            }
        }
        return def;
    }

    private static double readDouble(Map<String, Object> raw, String qualified, String fallback, double def) {
        Object val = getRaw(raw, qualified, fallback);
        if (val instanceof Number n) return n.doubleValue();
        if (val instanceof String s) {
            try {
                return Double.parseDouble(s.trim());
            } catch (NumberFormatException ignored) {
                return def;
            }
        }
        return def;
    }

    private static String readString(Map<String, Object> raw, String qualified, String fallback, String def) {
        Object val = getRaw(raw, qualified, fallback);
        return val instanceof String s ? s : def;
    }

    private static List<Integer> readIntList(Map<String, Object> raw, String qualified, String fallback, List<Integer> def) {
        Object val = getRaw(raw, qualified, fallback);
        if (!(val instanceof List<?> list)) return def;
        List<Integer> out = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Number n) {
                out.add(n.intValue());
            } else if (item instanceof String s) {
                try {
                    out.add(Integer.parseInt(s.trim()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return out;
    }

    private static String formatDouble(double value) {
        String formatted = String.format(Locale.ROOT, "%.4f", value);
        while (formatted.contains(".") && formatted.endsWith("0")) {
            formatted = formatted.substring(0, formatted.length() - 1);
        }
        if (formatted.endsWith(".")) {
            formatted = formatted + "0";
        }
        return formatted;
    }

    public boolean keepInventory() { return keepInventory; }
    public boolean skipOnPvp() { return skipOnPvp; }
    public double experienceKeepRatio() { return experienceKeepRatio; }
    public int minRespawnFoodLevel() { return minRespawnFoodLevel; }
    public List<Integer> respawnDebuffDurationsSecondsByDeath() { return respawnDebuffDurationsSecondsByDeath; }
    public int respawnDebuffStreakResetSeconds() { return respawnDebuffStreakResetSeconds; }
    public boolean showRespawnSummary() { return showRespawnSummary; }

    public double durabilityPercent() { return durabilityPercent; }
    public boolean allowBreak() { return allowBreak; }
    public boolean damageEquipped() { return damageEquipped; }
    public boolean damageAccessories() { return damageAccessories; }
    public boolean damageHotbar() { return damageHotbar; }
    public boolean damageInventory() { return damageInventory; }
}
