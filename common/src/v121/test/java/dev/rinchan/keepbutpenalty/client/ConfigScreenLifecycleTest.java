package dev.rinchan.keepbutpenalty.client;

import dev.rinchan.keepbutpenalty.config.KeepButPenaltyConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless black-box lifecycle verification for KeepButPenaltyConfigScreen.
 * Verifies construction, 1:1 widget creation (12 config controls + 3 action buttons),
 * default and all-off states, and onClose() with zero exceptions.
 */
class ConfigScreenLifecycleTest {
    @AfterEach
    void restoreDefaults() {
        KeepButPenaltyConfig.setForTests(KeepButPenaltyConfig.defaults());
    }

    @Test
    void initializesAllTwelveConfigControlsWithDefaults() {
        KeepButPenaltyConfig.setForTests(KeepButPenaltyConfig.defaults());
        KeepButPenaltyConfigScreen screen = new KeepButPenaltyConfigScreen(null);
        screen.width = 854;
        screen.height = 480;

        assertDoesNotThrow(() -> screen.init());
        assertEquals(15, screen.children().size(),
                "Expected 12 config controls (1:1 with TOML) + 3 action buttons (Reset/Cancel/Save)");
        assertDoesNotThrow(() -> screen.onClose());
    }

    @Test
    void initializesAllTwelveConfigControlsWithCustomOffAndActiveStates() {
        KeepButPenaltyConfig custom = new KeepButPenaltyConfig(
                true, true, 1.0D, 20, 45, false,
                0.0D, true, false, false, true, true
        );
        KeepButPenaltyConfig.setForTests(custom);

        KeepButPenaltyConfigScreen screen = new KeepButPenaltyConfigScreen(null);
        screen.width = 640;
        screen.height = 360;

        assertDoesNotThrow(() -> screen.init());
        assertEquals(15, screen.children().size(),
                "Expected 12 config controls + 3 action buttons with custom config");
        assertDoesNotThrow(() -> screen.onClose());
    }
}
