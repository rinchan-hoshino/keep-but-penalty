package dev.rinchan.keepbutpenalty.client;

import dev.rinchan.keepbutpenalty.config.KeepButPenaltyConfig;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Native zero-dependency configuration screen using vanilla Minecraft 1.20.1 widgets (1:1 with TOML, 13 options). */
public final class KeepButPenaltyConfigScreen extends Screen {
    private static final int SLIDER_MAX_STREAK_RESET_SECONDS = 3600;

    private enum DebuffPreset {
        OFF,
        FIXED_30,
        FIXED_60,
        STREAK,
        CUSTOM
    }

    private final Screen parent;
    private boolean keepInventory;
    private boolean skipOnPvp;
    private double experienceKeepRatio;
    private int minRespawnFoodLevel;
    private DebuffPreset debuffPreset;
    private List<Integer> customDebuffDurations;
    private int respawnDebuffStreakResetSeconds;
    private boolean showRespawnSummary;
    private double durabilityPercent;
    private boolean allowBreak;
    private boolean damageEquipped;
    private boolean damageAccessories;
    private boolean damageHotbar;
    private boolean damageInventory;

    public KeepButPenaltyConfigScreen(Screen parent) {
        super(Component.translatable("screen.keep_but_penalty.title"));
        this.parent = parent;
        loadFrom(KeepButPenaltyConfig.get());
    }

    private void loadFrom(KeepButPenaltyConfig cfg) {
        this.keepInventory = cfg.keepInventory();
        this.skipOnPvp = cfg.skipOnPvp();
        this.experienceKeepRatio = cfg.experienceKeepRatio();
        this.minRespawnFoodLevel = cfg.minRespawnFoodLevel();
        List<Integer> durations = cfg.respawnDebuffDurationsSecondsByDeath();
        this.debuffPreset = matchPreset(durations);
        this.customDebuffDurations = this.debuffPreset == DebuffPreset.CUSTOM ? List.copyOf(durations) : List.of();
        this.respawnDebuffStreakResetSeconds = cfg.respawnDebuffStreakResetSeconds();
        this.showRespawnSummary = cfg.showRespawnSummary();
        this.durabilityPercent = cfg.durabilityPercent();
        this.allowBreak = cfg.allowBreak();
        this.damageEquipped = cfg.damageEquipped();
        this.damageAccessories = cfg.damageAccessories();
        this.damageHotbar = cfg.damageHotbar();
        this.damageInventory = cfg.damageInventory();
    }

    private static DebuffPreset matchPreset(List<Integer> durations) {
        if (durations == null || durations.isEmpty()) return DebuffPreset.OFF;
        if (durations.equals(KeepButPenaltyConfig.PRESET_FIXED_30)) return DebuffPreset.FIXED_30;
        if (durations.equals(KeepButPenaltyConfig.PRESET_FIXED_60)) return DebuffPreset.FIXED_60;
        if (durations.equals(KeepButPenaltyConfig.PRESET_STREAK)) return DebuffPreset.STREAK;
        return DebuffPreset.CUSTOM;
    }

    private List<Integer> selectedDebuffDurations() {
        return switch (this.debuffPreset) {
            case OFF -> KeepButPenaltyConfig.PRESET_OFF;
            case FIXED_30 -> KeepButPenaltyConfig.PRESET_FIXED_30;
            case FIXED_60 -> KeepButPenaltyConfig.PRESET_FIXED_60;
            case STREAK -> KeepButPenaltyConfig.PRESET_STREAK;
            case CUSTOM -> this.customDebuffDurations;
        };
    }

    private Component debuffPresetLabel(DebuffPreset preset) {
        return switch (preset) {
            case OFF -> Component.translatable("screen.keep_but_penalty.debuff_preset.off");
            case FIXED_30 -> Component.translatable("screen.keep_but_penalty.debuff_preset.fixed_30");
            case FIXED_60 -> Component.translatable("screen.keep_but_penalty.debuff_preset.fixed_60");
            case STREAK -> Component.translatable("screen.keep_but_penalty.debuff_preset.streak");
            case CUSTOM -> Component.translatable(
                    "screen.keep_but_penalty.debuff_preset.custom",
                    this.customDebuffDurations.stream().map(String::valueOf).collect(Collectors.joining("/")));
        };
    }

    @Override
    protected void init() {
        int totalW = Math.min(340, this.width - 24);
        int gap = 8;
        int colW = (totalW - gap) / 2;
        int left = (this.width - totalW) / 2;
        int right = left + colW + gap;
        int y = 32;
        int stepY = 24;

        // Row 1: Keep Inventory | Skip on PvP
        this.addRenderableWidget(CycleButton.onOffBuilder(this.keepInventory)
                .create(left, y, colW, 20,
                        Component.translatable("screen.keep_but_penalty.keep_inventory"),
                        (btn, value) -> this.keepInventory = value));
        this.addRenderableWidget(CycleButton.onOffBuilder(this.skipOnPvp)
                .create(right, y, colW, 20,
                        Component.translatable("screen.keep_but_penalty.skip_on_pvp"),
                        (btn, value) -> this.skipOnPvp = value));
        y += stepY;

        // Row 2: XP Keep Ratio (100% = Off) | Min Respawn Food (20 = Off)
        this.addRenderableWidget(new PercentSlider(
                left, y, colW, 20,
                "screen.keep_but_penalty.xp_keep_ratio",
                100, "screen.keep_but_penalty.xp_keep_ratio_off",
                this.experienceKeepRatio,
                v -> this.experienceKeepRatio = v));
        this.addRenderableWidget(new IntSlider(
                right, y, colW, 20,
                "screen.keep_but_penalty.min_respawn_food",
                20, "screen.keep_but_penalty.min_respawn_food_off",
                0, 20, 1, this.minRespawnFoodLevel,
                v -> this.minRespawnFoodLevel = v));
        y += stepY;

        // Row 3: Respawn Weakness Preset | Streak Reset Seconds
        List<DebuffPreset> presetValues = this.customDebuffDurations.isEmpty()
                ? List.of(DebuffPreset.OFF, DebuffPreset.FIXED_30, DebuffPreset.FIXED_60, DebuffPreset.STREAK)
                : List.of(DebuffPreset.OFF, DebuffPreset.FIXED_30, DebuffPreset.FIXED_60, DebuffPreset.STREAK, DebuffPreset.CUSTOM);
        this.addRenderableWidget(CycleButton.<DebuffPreset>builder(this::debuffPresetLabel)
                .withValues(presetValues)
                .withInitialValue(this.debuffPreset)
                .create(left, y, colW, 20,
                        Component.translatable("screen.keep_but_penalty.respawn_debuff"),
                        (btn, value) -> this.debuffPreset = value));
        this.addRenderableWidget(new IntSlider(
                right, y, colW, 20,
                "screen.keep_but_penalty.streak_reset",
                -1, "",
                KeepButPenaltyConfig.MIN_STREAK_RESET_SECONDS,
                SLIDER_MAX_STREAK_RESET_SECONDS,
                60,
                this.respawnDebuffStreakResetSeconds,
                v -> this.respawnDebuffStreakResetSeconds = v));
        y += stepY;

        // Row 4: Durability Loss (0% = Off) | Allow Break
        this.addRenderableWidget(new PercentSlider(
                left, y, colW, 20,
                "screen.keep_but_penalty.durability_percent",
                0, "screen.keep_but_penalty.durability_percent_off",
                this.durabilityPercent,
                v -> this.durabilityPercent = v));
        this.addRenderableWidget(CycleButton.onOffBuilder(this.allowBreak)
                .create(right, y, colW, 20,
                        Component.translatable("screen.keep_but_penalty.allow_break"),
                        (btn, value) -> this.allowBreak = value));
        y += stepY;

        // Row 5: Damage Equipped | Damage Accessories
        this.addRenderableWidget(CycleButton.onOffBuilder(this.damageEquipped)
                .create(left, y, colW, 20,
                        Component.translatable("screen.keep_but_penalty.damage_equipped"),
                        (btn, value) -> this.damageEquipped = value));
        this.addRenderableWidget(CycleButton.onOffBuilder(this.damageAccessories)
                .create(right, y, colW, 20,
                        Component.translatable("screen.keep_but_penalty.damage_accessories"),
                        (btn, value) -> this.damageAccessories = value));
        y += stepY;

        // Row 6: Damage Hotbar | Damage Inventory
        this.addRenderableWidget(CycleButton.onOffBuilder(this.damageHotbar)
                .create(left, y, colW, 20,
                        Component.translatable("screen.keep_but_penalty.damage_hotbar"),
                        (btn, value) -> this.damageHotbar = value));
        this.addRenderableWidget(CycleButton.onOffBuilder(this.damageInventory)
                .create(right, y, colW, 20,
                        Component.translatable("screen.keep_but_penalty.damage_inventory"),
                        (btn, value) -> this.damageInventory = value));
        y += stepY;

        // Row 7: Show Respawn Summary
        this.addRenderableWidget(CycleButton.onOffBuilder(this.showRespawnSummary)
                .create(left, y, totalW, 20,
                        Component.translatable("screen.keep_but_penalty.show_summary"),
                        (btn, value) -> this.showRespawnSummary = value));

        // Bottom Action Buttons
        int btnY = Math.min(this.height - 28, y + 32);
        int btnW = (totalW - 12) / 3;
        this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.keep_but_penalty.reset"),
                        btn -> {
                            loadFrom(KeepButPenaltyConfig.defaults());
                            this.rebuildWidgets();
                        })
                .bounds(left, btnY, btnW, 20)
                .build());
        this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.keep_but_penalty.cancel"),
                        btn -> onClose())
                .bounds(left + btnW + 6, btnY, btnW, 20)
                .build());
        this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.keep_but_penalty.save"),
                        btn -> saveAndClose())
                .bounds(left + (btnW + 6) * 2, btnY, totalW - (btnW + 6) * 2, 20)
                .build());
    }

    private void saveAndClose() {
        KeepButPenaltyConfig updated = new KeepButPenaltyConfig(
                this.keepInventory,
                this.skipOnPvp,
                this.experienceKeepRatio,
                this.minRespawnFoodLevel,
                selectedDebuffDurations(),
                this.respawnDebuffStreakResetSeconds,
                this.showRespawnSummary,
                this.durabilityPercent,
                this.allowBreak,
                this.damageEquipped,
                this.damageAccessories,
                this.damageHotbar,
                this.damageInventory
        );
        KeepButPenaltyConfig.updateAndSave(updated);
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    private static final class PercentSlider extends AbstractSliderButton {
        private final String translationKey;
        private final int offPercent;
        private final String offTranslationKey;
        private final java.util.function.DoubleConsumer onChange;

        PercentSlider(
                int x, int y, int w, int h,
                String translationKey, int offPercent, String offTranslationKey,
                double initial, java.util.function.DoubleConsumer onChange
        ) {
            super(x, y, w, h, Component.empty(), Math.max(0.0D, Math.min(1.0D, initial)));
            this.translationKey = translationKey;
            this.offPercent = offPercent;
            this.offTranslationKey = offTranslationKey;
            this.onChange = onChange;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            int pct = (int) Math.round(this.value * 100.0D);
            if (pct == this.offPercent) {
                this.setMessage(Component.translatable(this.offTranslationKey));
            } else {
                this.setMessage(Component.translatable(this.translationKey, pct));
            }
        }

        @Override
        protected void applyValue() {
            double snapped = Math.round(this.value * 100.0D) / 100.0D;
            this.onChange.accept(snapped);
        }
    }

    private static final class IntSlider extends AbstractSliderButton {
        private final String translationKey;
        private final int offValue;
        private final String offTranslationKey;
        private final int min;
        private final int max;
        private final int step;
        private final int initialRaw;
        private boolean touched;
        private final java.util.function.IntConsumer onChange;

        IntSlider(
                int x, int y, int w, int h,
                String translationKey, int offValue, String offTranslationKey,
                int min, int max, int step, int initial, java.util.function.IntConsumer onChange
        ) {
            super(x, y, w, h, Component.empty(),
                    max > min ? (double) (Math.max(min, Math.min(max, initial)) - min) / (double) (max - min) : 0.0D);
            this.translationKey = translationKey;
            this.offValue = offValue;
            this.offTranslationKey = offTranslationKey;
            this.min = min;
            this.max = max;
            this.step = Math.max(1, step);
            this.initialRaw = initial;
            this.onChange = onChange;
            updateMessage();
        }

        private int currentInt() {
            if (!this.touched && this.initialRaw > this.max) {
                return this.initialRaw;
            }
            int raw = this.min + (int) Math.round(this.value * (this.max - this.min));
            int snapped = ((raw + this.step / 2) / this.step) * this.step;
            return Math.max(this.min, Math.min(this.max, snapped));
        }

        @Override
        protected void updateMessage() {
            int val = currentInt();
            if (this.offValue >= 0 && val == this.offValue) {
                this.setMessage(Component.translatable(this.offTranslationKey));
            } else {
                this.setMessage(Component.translatable(this.translationKey, val));
            }
        }

        @Override
        protected void applyValue() {
            this.touched = true;
            this.onChange.accept(currentInt());
        }
    }
}
