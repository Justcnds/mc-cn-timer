package com.cntimer.shell;

import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_3222;
import net.minecraft.class_437;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_811;
import net.minecraft.server.MinecraftServer;

public interface TimerHotEngine {
    void onHotLoaded(String reason);
    void onHotUnloading();
    void reloadTexturesFromDisk();
    void forceCleanupOnDisable(MinecraftServer server);

    int executeCommand(class_3222 sender, MinecraftServer server, String sub, String arg);

    class_1269 onTimerBlockUse(class_2680 state, class_1937 world, class_2338 pos, class_1657 player, class_1268 hand);
    boolean onTimerBlockLeftClick(class_1657 player, class_1937 world, class_2338 pos);

    void renderTimerBlock(TimerBlockEntity entity, float tickDelta, class_4587 matrices, class_4597 consumers, int light, int overlay);
    boolean renderTimerItem3D(class_1799 stack, class_811 mode, boolean leftHanded, class_4587 matrices, class_4597 consumers, int light);

    class_437 createConfigScreen(class_437 parent);
}
