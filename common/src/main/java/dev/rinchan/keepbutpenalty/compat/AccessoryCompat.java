package dev.rinchan.keepbutpenalty.compat;

import dev.rinchan.keepbutpenalty.KeepButPenalty;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Zero-dependency optional reflection bridge for Curios (Forge/NeoForge),
 * Trinkets (Fabric), and Accessories (Fabric/NeoForge).
 * Safe on all Minecraft versions including 26.x without compile-time mod dependencies.
 */
public final class AccessoryCompat {
    private static final System.Logger LOGGER = System.getLogger(KeepButPenalty.MOD_ID);

    private static volatile boolean curiosChecked;
    private static volatile Method curiosGetInventory;
    private static final AtomicBoolean curiosWarned = new AtomicBoolean();

    private static volatile boolean trinketsChecked;
    private static volatile Method trinketsGetComponent;
    private static final AtomicBoolean trinketsWarned = new AtomicBoolean();

    private static volatile boolean accessoriesChecked;
    private static volatile Method accessoriesGetOptionally;
    private static final AtomicBoolean accessoriesWarned = new AtomicBoolean();

    private AccessoryCompat() {}

    /**
     * Visits every functional equipped accessory stack across all loaded accessory frameworks
     * (Curios, Trinkets, Accessories). Cosmetic-only slots are intentionally excluded.
     */
    public static void forEachAccessoryStack(ServerPlayer player, Consumer<ItemStack> consumer) {
        forEachCuriosStack(player, consumer);
        forEachTrinketsStack(player, consumer);
        forEachAccessoriesStack(player, consumer);
    }

    private static void forEachCuriosStack(ServerPlayer player, Consumer<ItemStack> consumer) {
        Method getter = resolveCuriosGetter();
        if (getter == null) return;
        try {
            Object handler = unwrapOptionalLike(getter.invoke(null, player));
            if (handler == null) return;
            Object mapObj = handler.getClass().getMethod("getCurios").invoke(handler);
            if (!(mapObj instanceof Map<?, ?> map)) return;
            for (Object stacksHandler : map.values()) {
                if (stacksHandler == null) continue;
                Object dynHandler = stacksHandler.getClass().getMethod("getStacks").invoke(stacksHandler);
                if (dynHandler == null) continue;
                int slots = (Integer) dynHandler.getClass().getMethod("getSlots").invoke(dynHandler);
                Method getStack = dynHandler.getClass().getMethod("getStackInSlot", int.class);
                for (int i = 0; i < slots; i++) {
                    Object stackObj = getStack.invoke(dynHandler, i);
                    if (stackObj instanceof ItemStack stack && !stack.isEmpty()) {
                        consumer.accept(stack);
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            warnOnce(curiosWarned, "Curios", e);
        }
    }

    private static void forEachTrinketsStack(ServerPlayer player, Consumer<ItemStack> consumer) {
        Method getter = resolveTrinketsGetter();
        if (getter == null) return;
        try {
            Object component = unwrapOptionalLike(getter.invoke(null, player));
            if (component == null) return;
            Object equippedObj = component.getClass().getMethod("getAllEquipped").invoke(component);
            if (!(equippedObj instanceof List<?> equipped)) return;
            for (Object pair : equipped) {
                if (pair == null) continue;
                Object stackObj = extractTupleSecond(pair);
                if (stackObj instanceof ItemStack stack && !stack.isEmpty()) {
                    consumer.accept(stack);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            warnOnce(trinketsWarned, "Trinkets", e);
        }
    }

    private static void forEachAccessoriesStack(ServerPlayer player, Consumer<ItemStack> consumer) {
        Method getter = resolveAccessoriesGetter();
        if (getter == null) return;
        try {
            Object cap = unwrapOptionalLike(getter.invoke(null, player));
            if (cap == null) return;
            Object containersObj = cap.getClass().getMethod("getContainers").invoke(cap);
            if (!(containersObj instanceof Map<?, ?> containers)) return;
            for (Object container : containers.values()) {
                if (container == null) continue;
                Object inv = container.getClass().getMethod("getAccessories").invoke(container);
                if (inv instanceof Container vanillaContainer) {
                    int size = vanillaContainer.getContainerSize();
                    for (int i = 0; i < size; i++) {
                        ItemStack stack = vanillaContainer.getItem(i);
                        if (!stack.isEmpty()) {
                            consumer.accept(stack);
                        }
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            warnOnce(accessoriesWarned, "Accessories", e);
        }
    }

    private static Method resolveCuriosGetter() {
        if (!curiosChecked) {
            curiosGetInventory = resolveOptionalApi("top.theillusivec4.curios.api.CuriosApi", "getCuriosInventory");
            curiosChecked = true;
        }
        return curiosGetInventory;
    }

    private static Method resolveTrinketsGetter() {
        if (!trinketsChecked) {
            trinketsGetComponent = resolveOptionalApi("dev.emi.trinkets.api.TrinketsApi", "getTrinketComponent");
            trinketsChecked = true;
        }
        return trinketsGetComponent;
    }

    private static Method resolveAccessoriesGetter() {
        if (!accessoriesChecked) {
            accessoriesGetOptionally = resolveOptionalApi("io.wispforest.accessories.api.AccessoriesCapability", "getOptionally");
            accessoriesChecked = true;
        }
        return accessoriesGetOptionally;
    }

    private static Method resolveOptionalApi(String className, String methodName) {
        try {
            Class<?> api = Class.forName(className);
            return api.getMethod(methodName, LivingEntity.class);
        } catch (ClassNotFoundException | NoSuchMethodException | LinkageError absent) {
            return null;
        }
    }

    private static Object extractTupleSecond(Object pair) throws ReflectiveOperationException {
        for (String methodName : new String[]{"getB", "getRight", "method_15441"}) {
            try {
                return pair.getClass().getMethod(methodName).invoke(pair);
            } catch (NoSuchMethodException ignored) {
            }
        }
        throw new NoSuchMethodException("No supported tuple accessor on " + pair.getClass().getName());
    }

    private static Object unwrapOptionalLike(Object maybe) throws ReflectiveOperationException {
        if (maybe == null) return null;
        if (maybe instanceof Optional<?> opt) {
            return opt.orElse(null);
        }
        // Handle Forge 1.20.1 LazyOptional without importing Forge classes
        Boolean present = (Boolean) maybe.getClass().getMethod("isPresent").invoke(maybe);
        if (Boolean.TRUE.equals(present)) {
            return maybe.getClass().getMethod("orElse", Object.class).invoke(maybe, new Object[]{null});
        }
        return null;
    }

    private static void warnOnce(AtomicBoolean flag, String framework, Exception e) {
        if (flag.compareAndSet(false, true)) {
            LOGGER.log(System.Logger.Level.WARNING,
                    "Failed to inspect equipped " + framework + " slots for durability penalty: " + e.getMessage(), e);
        }
    }
}
