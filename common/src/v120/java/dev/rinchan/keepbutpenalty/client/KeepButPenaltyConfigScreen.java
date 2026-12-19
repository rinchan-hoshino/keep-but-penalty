package dev.rinchan.keepbutpenalty.client;

import dev.rinchan.keepbutpenalty.config.KeepButPenaltyConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Native zero-dependency configuration screen using vanilla Minecraft 1.20.1 widgets (1:1 with TOML). */
public final class KeepButPenaltyConfigScreen extends Screen {
    private final Screen parent;
    private boolean keepInventory;
    private boolean skipOnPvp;
    private double experienceKeepRatio;
    private int minRespawnFoodLevel;
    private int respawnDebuffSeconds;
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
        this.respawnDebuffSeconds = cfg.respawnDebuffSeconds();
        this.showRespawnSummary = cfg.showRespawnSummary();
        this.durabilityPercent = cfg.durabilityPercent();
        this.allowBreak = cfg.allowBreak();
        this.damageEquipped = cfg.damageEquipped();
        this.damageAccessories = cfg.damageAccessories();
        this.damageHotbar = cfg.damageHotbar();
        this.damageInventory = cfg.damageInventory();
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

        // Row 3: Respawn Weakness (0 = Off) | Show Respawn Summary
        this.addRenderableWidget(new IntSlider(
                left, y, colW, 20,
                "screen.keep_but_penalty.respawn_debuff",
                0, "screen.keep_but_penalty.respawn_debuff_off",
                0, KeepButPenaltyConfig.MAX_DEBUFF_SECONDS, 5, this.respawnDebuffSeconds,
                v -> this.respawnDebuffSeconds = v));
        this.addRenderableWidget(CycleButton.onOffBuilder(this.showRespawnSummary)
                .create(right, y, colW, 20,
                        Component.translatable("screen.keep_but_penalty.show_summary"),
                        (btn, value) -> this.showRespawnSummary = value));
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
                this.respawnDebuffSeconds,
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
            this.onChange = onChange;
            updateMessage();
        }

        private int currentInt() {
            int raw = this.min + (int) Math.round(this.value * (this.max - this.min));
            int snapped = ((raw + this.step / 2) / this.step) * this.step;
            return Math.max(this.min, Math.min(this.max, snapped));
        }

        @Override
        protected void updateMessage() {
            int val = currentInt();
            if (val == this.offValue) {
                this.setMessage(Component.translatable(this.offTranslationKey));
            } else {
                this.setMessage(Component.translatable(this.translationKey, val));
            }
        }

        @Override
        protected void applyValue() {
            this.onChange.accept(currentInt());
        }
    }
}
