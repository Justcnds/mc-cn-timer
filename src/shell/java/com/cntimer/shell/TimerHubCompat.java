package com.cntimer.shell;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1799;
import net.minecraft.class_2378;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_7923;
import net.minecraft.server.MinecraftServer;

import java.util.List;
import java.util.function.Supplier;

/**
 * Zero-dependency optional bridge to mc-cn-hub (F9).
 * Works 100% standalone with its own Creative Tab when mc-cn-hub is absent,
 * and integrates seamlessly into F9 Hub when mc-cn-hub is installed!
 */
public final class TimerHubCompat {
    private static final boolean HUB_LOADED = FabricLoader.getInstance().isModLoaded("cnhub");
    private static volatile boolean standaloneEnabled = true;

    private TimerHubCompat() {}

    public static boolean isHubLoaded() {
        return HUB_LOADED;
    }

    public static boolean isEnabled(String modId) {
        return HUB_LOADED ? TimerHubRealBridge.isEnabled(modId) : standaloneEnabled;
    }

    public static void setEnabled(String modId, boolean enabled, MinecraftServer server, boolean broadcast) {
        standaloneEnabled = enabled;
        if (HUB_LOADED) {
            TimerHubRealBridge.setEnabled(modId, enabled, server, broadcast);
        } else if (!enabled && server != null) {
            TimerHotEngine e = TimerBridge.getEngine();
            if (e != null) e.forceCleanupOnDisable(server);
        }
    }

    public static void registerMain(Supplier<List<class_1799>> items) {
        if (HUB_LOADED) {
            TimerHubRealBridge.registerMain(items);
        } else {
            class_2378.method_10230(
                    class_7923.field_44687,
                    new class_2960(TimerBridge.MOD_ID, "main"),
                    FabricItemGroup.builder()
                            .method_47321(class_2561.method_43470(TimerBridge.DISPLAY_NAME))
                            .method_47320(() -> new class_1799(TimerBridge.ITEM_TIMER))
                            .method_47317((displayCtx, entries) -> {
                                for (class_1799 stack : items.get()) {
                                    entries.method_45420(stack);
                                }
                            })
                            .method_47324()
            );
        }
    }

    public static void registerClient() {
        if (HUB_LOADED) {
            TimerHubRealBridge.registerClient();
        }
    }
}
