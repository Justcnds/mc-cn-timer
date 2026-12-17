package com.cntimer.shell;

import com.cnhub.api.CnHubApi;
import net.minecraft.class_1799;
import net.minecraft.class_310;
import net.minecraft.server.MinecraftServer;

import java.util.List;
import java.util.function.Supplier;

final class TimerHubRealBridge {
    private TimerHubRealBridge() {}

    static boolean isEnabled(String modId) {
        return CnHubApi.isEnabled(modId);
    }

    static void setEnabled(String modId, boolean enabled, MinecraftServer server, boolean broadcast) {
        CnHubApi.setEnabled(modId, enabled, server, broadcast);
    }

    static void registerMain(Supplier<List<class_1799>> items) {
        CnHubApi.registerCreativeItems(TimerBridge.MOD_ID, TimerBridge.DISPLAY_NAME, 85, items);
        CnHubApi.registerMod(new CnHubApi.ModDescriptor(
                TimerBridge.MOD_ID,
                TimerBridge.DISPLAY_NAME,
                "60°倾角桌面秒表 · 右键启停 · 左键归零",
                CnHubApi.ModCategory.GAMEPLAY,
                85,
                true,
                (enabled, server) -> {
                    if (!enabled && server != null) {
                        TimerHotEngine e = TimerBridge.getEngine();
                        if (e != null) e.forceCleanupOnDisable(server);
                    }
                }
        ));
    }

    static void registerClient() {
        CnHubApi.setClientMenuOpener(TimerBridge.MOD_ID, () -> {
            class_310 mc = class_310.method_1551();
            TimerHotEngine e = TimerBridge.getEngine();
            if (mc != null && e != null) {
                mc.method_1507(e.createConfigScreen(mc.field_1755));
            }
        });
    }
}
