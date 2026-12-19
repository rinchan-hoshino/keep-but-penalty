package dev.rinchan.keepbutpenalty;

import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Minecraft 1.21.1 version bridge. */
public final class VersionBridge {
    private static final TagKey<Item> EXCLUDED_TAG = TagKey.create(
            Registries.ITEM, ResourceLocation.fromNamespaceAndPath(KeepButPenalty.MOD_ID, "excluded"));
    private static final int HOTBAR_SIZE = 9;

    private VersionBridge() {}

    public static boolean isExcluded(ItemStack stack) {
        return stack.is(EXCLUDED_TAG);
    }

    public static void hurtAndBreak(ItemStack stack, int amount, ServerPlayer player, EquipmentSlot slot) {
        if (slot != null) {
            stack.hurtAndBreak(amount, player, slot);
        } else if (player.level() instanceof ServerLevel serverLevel) {
            stack.hurtAndBreak(amount, serverLevel, player, item -> {});
        }
    }

    public static boolean addMobEffect(ServerPlayer player, String effectId, int durationTicks, int amplifier) {
        ResourceLocation id = ResourceLocation.tryParse(effectId);
        if (id == null) {
            return false;
        }
        return BuiltInRegistries.MOB_EFFECT.getHolder(id)
                .map(effect -> player.addEffect(new MobEffectInstance(effect, durationTicks, amplifier)))
                .orElse(false);
    }

    public static void sendActionBar(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    public static void forEachHotbarItem(ServerPlayer player, Consumer<ItemStack> consumer) {
        var items = player.getInventory().items;
        int end = Math.min(HOTBAR_SIZE, items.size());
        for (int i = 0; i < end; i++) {
            consumer.accept(items.get(i));
        }
    }

    public static void forEachMainInventoryItem(ServerPlayer player, Consumer<ItemStack> consumer) {
        var items = player.getInventory().items;
        for (int i = HOTBAR_SIZE; i < items.size(); i++) {
            consumer.accept(items.get(i));
        }
    }
}
