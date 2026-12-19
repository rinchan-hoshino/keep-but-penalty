package dev.rinchan.keepbutpenalty.config;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class KeepButPenaltyConfigTest {
    @Test
    void defaultsMatchV210DesignSpec() {
        KeepButPenaltyConfig cfg = KeepButPenaltyConfig.defaults();
        assertTrue(cfg.keepInventory());
        assertFalse(cfg.skipOnPvp());
        assertEquals(0.75D, cfg.experienceKeepRatio(), 1e-6);
        assertEquals(6, cfg.minRespawnFoodLevel());
        assertEquals(List.of(), cfg.respawnDebuffDurationsSecondsByDeath());
        assertEquals(600, cfg.respawnDebuffStreakResetSeconds());
        assertTrue(cfg.showRespawnSummary());

        assertEquals(0.10D, cfg.durabilityPercent(), 1e-6);
        assertFalse(cfg.allowBreak());
        assertTrue(cfg.damageEquipped());
        assertTrue(cfg.damageAccessories());
        assertFalse(cfg.damageHotbar());
        assertFalse(cfg.damageInventory());
    }

    @Test
    void tomlRoundTripPreservesAllThirteenFields() {
        KeepButPenaltyConfig original = new KeepButPenaltyConfig(
                true, true, 0.60D, 8, List.of(0, 30, 60, 120), 900, false,
                0.15D, true, false, false, true, true
        );
        String toml = original.toToml();
        KeepButPenaltyConfig parsed = KeepButPenaltyConfig.parse(toml, false);

        assertEquals(original.keepInventory(), parsed.keepInventory());
        assertEquals(original.skipOnPvp(), parsed.skipOnPvp());
        assertEquals(original.experienceKeepRatio(), parsed.experienceKeepRatio(), 1e-4);
        assertEquals(original.minRespawnFoodLevel(), parsed.minRespawnFoodLevel());
        assertEquals(original.respawnDebuffDurationsSecondsByDeath(), parsed.respawnDebuffDurationsSecondsByDeath());
        assertEquals(original.respawnDebuffStreakResetSeconds(), parsed.respawnDebuffStreakResetSeconds());
        assertEquals(original.showRespawnSummary(), parsed.showRespawnSummary());
        assertEquals(original.durabilityPercent(), parsed.durabilityPercent(), 1e-4);
        assertEquals(original.allowBreak(), parsed.allowBreak());
        assertEquals(original.damageEquipped(), parsed.damageEquipped());
        assertEquals(original.damageAccessories(), parsed.damageAccessories());
        assertEquals(original.damageHotbar(), parsed.damageHotbar());
        assertEquals(original.damageInventory(), parsed.damageInventory());

        // Verify no legacy keys appear in emitted TOML
        assertFalse(toml.contains("enableExperiencePenalty"));
        assertFalse(toml.contains("enableDurabilityPenalty"));
        assertFalse(toml.contains("preserveHungerOnDeath"));
        assertFalse(toml.contains("respawnDebuffs ="));
        assertFalse(toml.contains("penaltyMode"));
        assertFalse(toml.contains("durabilityFlat"));
        assertFalse(toml.contains("damageCurios"));
        assertFalse(toml.contains("damageTrinkets"));
        assertFalse(toml.contains("damageArmor"));
        assertFalse(toml.contains("excludedItems"));
    }

    @Test
    void migratesV20xTomlPreservingProgressiveScheduleAndRewritesCleanSchema(@TempDir Path tempDir) throws Exception {
        String v20x = """
                [death]
                keepInventory = true
                enableExperiencePenalty = false
                experienceKeepRatio = 0.50
                preserveHungerOnDeath = false
                minRespawnFoodLevel = 6
                skipOnPvp = true
                respawnDebuffs = ["minecraft:weakness,45,1", "minecraft:slowness,45,1"]
                respawnDebuffDurationsSecondsByDeath = [0, 30, 60, 120]
                respawnDebuffStreakResetSeconds = 600
                showRespawnSummary = false

                [durability]
                enableDurabilityPenalty = true
                penaltyMode = "FLAT"
                durabilityPercent = 0.10
                durabilityFlat = 160
                allowBreak = true
                damageArmor = false
                damageMainHand = false
                damageOffHand = false
                damageHotbar = true
                damageInventory = true
                damageCurios = false
                damageTrinkets = false
                damageAccessories = false
                excludedItems = ["#keep_but_penalty:excluded"]
                """;
        Path primary = tempDir.resolve(KeepButPenaltyConfig.FILE_NAME);
        Files.writeString(primary, v20x, StandardCharsets.UTF_8);

        KeepButPenaltyConfig migrated = KeepButPenaltyConfig.load(tempDir);

        assertTrue(migrated.keepInventory());
        assertTrue(migrated.skipOnPvp());
        assertEquals(1.0D, migrated.experienceKeepRatio(), 1e-6);
        assertEquals(20, migrated.minRespawnFoodLevel());
        assertEquals(List.of(0, 30, 60, 120), migrated.respawnDebuffDurationsSecondsByDeath());
        assertEquals(600, migrated.respawnDebuffStreakResetSeconds());
        assertFalse(migrated.showRespawnSummary());

        assertEquals(0.20D, migrated.durabilityPercent(), 1e-6);
        assertTrue(migrated.allowBreak());
        assertFalse(migrated.damageEquipped());
        assertFalse(migrated.damageAccessories());
        assertTrue(migrated.damageHotbar());
        assertTrue(migrated.damageInventory());

        // File must be rewritten without legacy keys
        String rewritten = Files.readString(primary, StandardCharsets.UTF_8);
        assertFalse(rewritten.contains("enableExperiencePenalty"));
        assertFalse(rewritten.contains("penaltyMode"));
        assertFalse(rewritten.contains("damageCurios"));
        assertFalse(rewritten.contains("respawnDebuffs ="));
        assertTrue(rewritten.contains("damageEquipped = false"));
        assertTrue(rewritten.contains("respawnDebuffDurationsSecondsByDeath = [0, 30, 60, 120]"));
    }

    @Test
    void migratesLegacyCommonTomlWithActiveFlatDurabilityAndSchedule(@TempDir Path tempDir) throws Exception {
        String legacy = """
                [death]
                keepInventory = true
                enableExperiencePenalty = true
                experienceKeepRatio = 0.5
                respawnDebuffs = ["minecraft:slowness,30,1"]
                respawnDebuffDurationsSecondsByDeath = [0, 15, 30]
                respawnDebuffStreakResetSeconds = 300

                [durability]
                enableDurabilityPenalty = true
                durabilityLoss = 125
                allowZeroDurability = true
                damageArmor = true
                damageMainHand = false
                damageOffHand = true
                damageCurios = false
                damageAccessories = true
                """;
        Files.writeString(tempDir.resolve(KeepButPenaltyConfig.LEGACY_FILE_NAME), legacy, StandardCharsets.UTF_8);

        KeepButPenaltyConfig migrated = KeepButPenaltyConfig.load(tempDir);
        assertTrue(Files.isRegularFile(tempDir.resolve(KeepButPenaltyConfig.FILE_NAME)));
        assertEquals(0.5D, migrated.experienceKeepRatio(), 1e-6);
        assertEquals(List.of(0, 15, 30), migrated.respawnDebuffDurationsSecondsByDeath());
        assertEquals(300, migrated.respawnDebuffStreakResetSeconds());
        assertEquals(6, migrated.minRespawnFoodLevel());

        assertEquals(0.16D, migrated.durabilityPercent(), 1e-6);
        assertTrue(migrated.allowBreak());
        assertTrue(migrated.damageEquipped());
        assertTrue(migrated.damageAccessories());
        assertFalse(migrated.damageHotbar());
        assertFalse(migrated.damageInventory());
    }

    @Test
    void migratesLegacyDisabledDurabilityToZeroPercent(@TempDir Path tempDir) throws Exception {
        String legacy = """
                [durability]
                enableDurabilityPenalty = false
                durabilityLoss = 80
                damageCurios = false
                """;
        Files.writeString(tempDir.resolve(KeepButPenaltyConfig.LEGACY_FILE_NAME), legacy, StandardCharsets.UTF_8);

        KeepButPenaltyConfig migrated = KeepButPenaltyConfig.load(tempDir);
        assertEquals(0.0D, migrated.durabilityPercent(), 1e-6);
        assertFalse(migrated.damageAccessories());
    }

    @Test
    void migratesFlatPointsToBoundedPercent() {
        assertEquals(0.0D, KeepButPenaltyConfig.migrateFlatToPercent(0), 1e-6);
        assertEquals(0.0D, KeepButPenaltyConfig.migrateFlatToPercent(-10), 1e-6);
        assertEquals(0.01D, KeepButPenaltyConfig.migrateFlatToPercent(1), 1e-6);
        assertEquals(0.10D, KeepButPenaltyConfig.migrateFlatToPercent(80), 1e-6);
        assertEquals(0.16D, KeepButPenaltyConfig.migrateFlatToPercent(125), 1e-6);
        assertEquals(1.0D, KeepButPenaltyConfig.migrateFlatToPercent(5000), 1e-6);
    }

    @Test
    void migratesLegacyRespawnDebuffsOnlyToSingleElementDurationList() {
        String oldCfg = """
                [death]
                respawnDebuffs = ["minecraft:weakness,60,0"]
                """;
        KeepButPenaltyConfig parsed = KeepButPenaltyConfig.parse(oldCfg, false);
        assertEquals(List.of(60), parsed.respawnDebuffDurationsSecondsByDeath());
    }

    @Test
    void clampsStreakResetSecondsToValidRange() {
        String raw = """
                [death]
                respawnDebuffStreakResetSeconds = 5
                """;
        KeepButPenaltyConfig parsed = KeepButPenaltyConfig.parse(raw, false);
        assertEquals(KeepButPenaltyConfig.MIN_STREAK_RESET_SECONDS, parsed.respawnDebuffStreakResetSeconds());
    }
}
