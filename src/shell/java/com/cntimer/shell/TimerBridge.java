package com.cntimer.shell;

import net.minecraft.class_1792;
import net.minecraft.class_2248;
import net.minecraft.class_2591;
import net.minecraft.class_2960;

/**
 * Static bridge residing permanently in KnotClassLoader for mc-cn-timer.
 */
public final class TimerBridge {
    public static final String MOD_ID = "cntimer";
    public static final String DISPLAY_NAME = "桌面计时器";

    public static final class_2960 S2C_HOT_RELOAD = new class_2960(MOD_ID, "s2c_hot_reload");

    public static class_2248 BLOCK_TIMER;
    public static class_1792 ITEM_TIMER;
    public static class_2591<TimerBlockEntity> BE_TIMER;

    // Raw GLFW hardware mouse-press nanoTime (bypasses Minecraft's 50ms / 20 TPS tick quantization!)
    public static volatile long LAST_RAW_RIGHT_CLICK_NANO = 0L;

    private static volatile TimerHotEngine engine;

    private TimerBridge() {}

    public static TimerHotEngine getEngine() {
        return engine;
    }

    public static void setEngine(TimerHotEngine next) {
        engine = next;
    }
}
