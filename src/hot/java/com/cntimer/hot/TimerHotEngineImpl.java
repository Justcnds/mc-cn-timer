package com.cntimer.hot;

import com.cntimer.shell.TimerBlock;
import com.cntimer.shell.TimerBlockEntity;
import com.cntimer.shell.TimerBridge;
import com.cntimer.shell.TimerHotEngine;
import com.cntimer.shell.TimerHubCompat;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1542;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1921;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_239;
import net.minecraft.class_2487;
import net.minecraft.class_2540;
import net.minecraft.class_2561;
import net.minecraft.class_2680;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_3222;
import net.minecraft.class_327;
import net.minecraft.class_3417;
import net.minecraft.class_3419;
import net.minecraft.class_3965;
import net.minecraft.class_437;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_4608;
import net.minecraft.class_811;
import net.minecraft.server.MinecraftServer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hot-reloadable core engine for Desktop Stopwatch Timer ("桌面计时器").
 */
public final class TimerHotEngineImpl implements TimerHotEngine {
    private final TimerConfig config = TimerConfig.load();
    // Sub-tick 1ms precision click handoff using raw GLFW mouse-press nanoTime
    // (eliminates BOTH client and server 50ms / 20 TPS tick quantization -> true 1ms accuracy!)
    private final Map<class_2338, long[]> activeClientRun = new ConcurrentHashMap<>();
    private final Map<class_2338, long[]> clientFrozenPreview = new ConcurrentHashMap<>();
    private final Map<class_2338, long[]> pendingExactAction = new ConcurrentHashMap<>();

    public TimerConfig getConfig() {
        return config;
    }

    @Override
    public void onHotLoaded(String reason) {
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            reloadTexturesFromDisk();
        }
    }

    @Override
    public void onHotUnloading() {
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            BlenderTimerMesh.destroyGl();
        }
    }

    @Override
    public void reloadTexturesFromDisk() {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) return;
        class_310 mc = class_310.method_1551();
        if (mc == null) return;
        if (!RenderSystem.isOnRenderThread()) {
            mc.execute(this::reloadTexturesFromDisk);
            return;
        }
        BlenderTimerMesh.destroyGl();
        BlenderTimerMesh.ensureLoaded();
    }

    @Override
    public void forceCleanupOnDisable(MinecraftServer server) {
        // Nothing destructive to clean up on disable
    }

    public void toggleModBidirectionalFromUi(boolean next) {
        class_310 mc = class_310.method_1551();
        MinecraftServer srv = (mc != null) ? mc.method_1576() : null;
        TimerHubCompat.setEnabled(TimerBridge.MOD_ID, next, srv, true);
        if (TimerHubCompat.isHubLoaded() && mc != null && mc.method_1562() != null) {
            try {
                class_2540 buf = PacketByteBufs.create();
                buf.method_10814("toggle");
                buf.method_10814(TimerBridge.MOD_ID);
                buf.writeBoolean(next);
                class_2960 ch = new class_2960("cnhub", "c2s_action");
                if (ClientPlayNetworking.canSend(ch)) ClientPlayNetworking.send(ch, buf);
            } catch (Throwable ignored) {}
        }
    }

    @Override
    public int executeCommand(class_3222 sender, MinecraftServer server, String sub, String arg) {
        if (sender == null) return 0;
        String s = (sub == null) ? "help" : sub.toLowerCase(Locale.ROOT);
        switch (s) {
            case "give" -> {
                class_1799 stack = new class_1799(TimerBridge.ITEM_TIMER);
                if (!sender.method_31548().method_7394(stack)) {
                    class_1937 w = sender.method_37908();
                    w.method_8649(new class_1542(w, sender.method_23317(), sender.method_23318() + 0.5, sender.method_23321(), stack));
                }
                sender.method_7353(class_2561.method_43470("§a[桌面计时器] 已发放桌面电子计时器！右键启停，左键归零，潜行左键收回。"), false);
                return 1;
            }
            default -> {
                sender.method_7353(class_2561.method_43470("§6=== 桌面计时器 (/timer) ==="), false);
                sender.method_7353(class_2561.method_43470("§e/timer give §7- 领取桌面电子计时器"), false);
                sender.method_7353(class_2561.method_43470("§e/timer reload §7- 零重启热重载代码与3D模型"), false);
                return 1;
            }
        }
    }

    @Override
    public class_1269 onTimerBlockUse(class_2680 state, class_1937 world, class_2338 pos,
                                      class_1657 player, class_1268 hand) {
        if (hand != class_1268.field_5808) return class_1269.field_5811;
        if (world.field_9236) {
            if (world.method_8321(pos) instanceof TimerBlockEntity be) {
                long nowNano = System.nanoTime();
                long rawClick = TimerBridge.LAST_RAW_RIGHT_CLICK_NANO;
                long clickNano = (rawClick > 0L && (nowNano - rawClick) >= 0L && (nowNano - rawClick) < 250_000_000L)
                        ? rawClick : nowNano;
                class_2338 key = pos.method_10062();
                if (be.isRunning()) {
                    long[] run = activeClientRun.remove(key);
                    long exactMs = (run != null)
                            ? (run[0] + Math.max(0L, (clickNano - run[1]) / 1_000_000L))
                            : be.getLiveElapsedMs();
                    clientFrozenPreview.put(key, new long[]{exactMs, nowNano + 400_000_000L});
                    pendingExactAction.put(key, new long[]{1L, exactMs, clickNano});
                } else {
                    clientFrozenPreview.remove(key);
                    long baseMs = be.getLiveElapsedMs();
                    activeClientRun.put(key, new long[]{baseMs, clickNano});
                    pendingExactAction.put(key, new long[]{0L, baseMs, clickNano});
                }
            }
            return class_1269.field_5812;
        }
        if (world.method_8321(pos) instanceof TimerBlockEntity be) {
            long[] exact = pendingExactAction.remove(pos);
            long nowNano = System.nanoTime();
            boolean fresh = (exact != null && (nowNano - exact[2]) >= 0L && (nowNano - exact[2]) < 800_000_000L);
            boolean nowRunning;
            if (be.isRunning()) {
                long finalMs = (fresh && exact[0] == 1L) ? exact[1] : be.getLiveElapsedMs();
                applyExactTimerState(world, pos, state, be, false, finalMs);
                nowRunning = false;
            } else {
                long baseMs = be.getLiveElapsedMs();
                long subTickOffset = (fresh && exact[0] == 0L) ? Math.max(0L, Math.min(120L, (nowNano - exact[2]) / 1_000_000L)) : 0L;
                applyExactTimerState(world, pos, state, be, true, baseMs + subTickOffset);
                nowRunning = true;
            }
            if (config.playSounds && config.soundVolume > 0.01f) {
                world.method_8396(null, pos, class_3417.field_14697, class_3419.field_15245,
                        config.soundVolume * 0.85f, nowRunning ? 1.45f : 0.92f);
            }
        }
        return class_1269.field_21466;
    }

    private static void applyExactTimerState(class_1937 world, class_2338 pos, class_2680 state,
                                             TimerBlockEntity be, boolean running, long exactElapsedMs) {
        class_2487 tag = new class_2487();
        tag.method_10556("Running", running);
        tag.method_10544("ElapsedMs", Math.max(0L, exactElapsedMs));
        be.method_11014(tag);
        be.method_5431();
        world.method_8413(pos, state, state, 3);
    }

    @Override
    public boolean onTimerBlockLeftClick(class_1657 player, class_1937 world, class_2338 pos) {
        if (!config.leftClickReset) return false;
        activeClientRun.remove(pos);
        clientFrozenPreview.remove(pos);
        pendingExactAction.remove(pos);
        if (!world.field_9236) {
            if (world.method_8321(pos) instanceof TimerBlockEntity be) {
                be.resetServer();
                if (config.playSounds && config.soundVolume > 0.01f) {
                    world.method_8396(null, pos, class_3417.field_14697, class_3419.field_15245,
                            config.soundVolume * 0.85f, 0.72f);
                }
            }
        }
        return true;
    }

    private static boolean isCrosshairOnPos(class_2338 pos) {
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.field_1765 == null || mc.field_1765.method_17783() != class_239.class_240.field_1332) {
            return false;
        }
        return mc.field_1765 instanceof class_3965 bhr && pos.equals(bhr.method_17777());
    }

    public static String formatStopwatch(long totalMs) {
        long safe = Math.max(0L, totalMs);
        long minutes = (safe / 60_000L) % 100L;
        long seconds = (safe / 1_000L) % 60L;
        long centis = (safe / 10L) % 100L; // 2-digit 10ms precision -> 00:00:00!
        return String.format(Locale.US, "%02d:%02d:%02d", minutes, seconds, centis);
    }

    @Override
    public void renderTimerBlock(TimerBlockEntity entity, float tickDelta,
                                 class_4587 matrices, class_4597 consumers, int light, int overlay) {
        if (entity == null || !BlenderTimerMesh.isAvailable()) return;
        class_2680 st = entity.method_11010();
        class_2350 dir = st.method_28498(TimerBlock.FACING) ? st.method_11654(TimerBlock.FACING) : class_2350.field_11043;
        float yawDeg = dir.method_10144();

        matrices.method_22903();
        matrices.method_46416(0.5f, 0.0f, 0.5f);
        matrices.method_22907(new Quaternionf().rotationY((float) Math.toRadians(-yawDeg)));

        // 1. Render Blender-sculpted 60-degree tilted MC-Style Desktop Stopwatch chassis
        BlenderTimerMesh.render(matrices, consumers, light);

        // 2. Render crisp glowing 00:00:00 digital readout flush on the 60-degree tilted glass face!
        matrices.method_22903();
        matrices.method_46416(0.0f, 0.24f, 0.03f);
        matrices.method_22907(new Quaternionf().rotationX((float) Math.toRadians(-30.0)));
        matrices.method_46416(0.0f, 0.0f, 0.075f);

        class_2338 pos = entity.method_11016();
        boolean running = entity.isRunning();
        long nowNano = System.nanoTime();
        long liveMs;
        if (running) {
            long[] frozen = clientFrozenPreview.get(pos);
            if (frozen != null && nowNano < frozen[1]) {
                // Already clicked Pause on client -> stay frozen at exact click ms until server packet confirms!
                liveMs = frozen[0];
                running = false;
            } else {
                long[] run = activeClientRun.get(pos);
                long rawClick = TimerBridge.LAST_RAW_RIGHT_CLICK_NANO;
                boolean justClickedThisTimer = (run != null && rawClick > run[1]
                        && (nowNano - rawClick) >= 0L && (nowNano - rawClick) < 180_000_000L
                        && isCrosshairOnPos(pos));
                if (justClickedThisTimer) {
                    // Instant zero-latency hardware-click freeze BEFORE the next 50ms MC tick even runs!
                    liveMs = run[0] + Math.max(0L, (rawClick - run[1]) / 1_000_000L);
                    clientFrozenPreview.put(pos.method_10062(), new long[]{liveMs, nowNano + 400_000_000L});
                    running = false;
                } else {
                    liveMs = (run != null)
                            ? (run[0] + Math.max(0L, (nowNano - run[1]) / 1_000_000L))
                            : entity.getLiveElapsedMs();
                }
            }
        } else {
            activeClientRun.remove(pos);
            clientFrozenPreview.remove(pos);
            liveMs = entity.getLiveElapsedMs();
        }
        String timeStr = formatStopwatch(liveMs);

        // Optional glowing status LED dot in upper-right corner of glass bezel
        if (config.showStatusDot) {
            class_2960 wTex = BlenderTimerMesh.getWhiteTex();
            if (wTex != null) {
                int r = running ? 64 : 230;
                int g = running ? 245 : 168;
                int b = running ? 152 : 68;
                class_4588 vc = consumers.getBuffer(class_1921.method_23580(wTex));
                class_4587.class_4665 e = matrices.method_23760();
                Matrix4f m = e.method_23761();
                Matrix3f n = e.method_23762();
                float lx = 0.265f, ly = 0.088f, hs = 0.016f;
                vc.method_22918(m, lx - hs, ly - hs, 0.001f).method_1336(r, g, b, 255).method_22913(0, 1).method_22922(class_4608.field_21444).method_22916(0x00F000F0).method_23763(n, 0, 0, 1).method_1344();
                vc.method_22918(m, lx + hs, ly - hs, 0.001f).method_1336(r, g, b, 255).method_22913(1, 1).method_22922(class_4608.field_21444).method_22916(0x00F000F0).method_23763(n, 0, 0, 1).method_1344();
                vc.method_22918(m, lx + hs, ly + hs, 0.001f).method_1336(r, g, b, 255).method_22913(1, 0).method_22922(class_4608.field_21444).method_22916(0x00F000F0).method_23763(n, 0, 0, 1).method_1344();
                vc.method_22918(m, lx - hs, ly + hs, 0.001f).method_1336(r, g, b, 255).method_22913(0, 0).method_22922(class_4608.field_21444).method_22916(0x00F000F0).method_23763(n, 0, 0, 1).method_1344();
            }
        }

        class_310 mc = class_310.method_1551();
        if (mc != null && mc.field_1772 != null) {
            class_327 tr = mc.field_1772;
            float sc = 0.0132f * config.digitScale;
            matrices.method_22905(sc, -sc, sc);
            float tw = tr.method_1727(timeStr);
            int col = running ? config.getRunningDigitColor() : config.getPausedDigitColor();
            tr.method_27521(timeStr, -tw * 0.5f, -4.0f, col, false,
                    matrices.method_23760().method_23761(), consumers,
                    class_327.class_6415.field_33993, 0, 0x00F000F0);
        }
        matrices.method_22909();
        matrices.method_22909();
    }

    @Override
    public boolean renderTimerItem3D(class_1799 stack, class_811 mode, boolean leftHanded,
                                     class_4587 matrices, class_4597 consumers, int light) {
        if (!BlenderTimerMesh.isAvailable()) return false;
        String mName = (mode != null) ? mode.method_15434() : "none";
        matrices.method_22903();
        int useLight = light;
        switch (mName) {
            case "gui" -> {
                matrices.method_46416(0.0f, -0.22f, 0.0f);
                matrices.method_22907(new Quaternionf().rotationX((float) Math.toRadians(22.0)));
                matrices.method_22907(new Quaternionf().rotationY((float) Math.toRadians(-32.0)));
                matrices.method_22905(1.02f, 1.02f, 1.02f);
                useLight = 0x00F000F0;
            }
            case "firstperson_righthand" -> {
                matrices.method_46416(0.02f, -0.16f, -0.04f);
                matrices.method_22907(new Quaternionf().rotationY((float) Math.toRadians(156.0)));
                matrices.method_22905(0.76f, 0.76f, 0.76f);
            }
            case "firstperson_lefthand" -> {
                matrices.method_46416(-0.02f, -0.16f, -0.04f);
                matrices.method_22907(new Quaternionf().rotationY((float) Math.toRadians(-156.0)));
                matrices.method_22905(0.76f, 0.76f, 0.76f);
            }
            case "ground" -> {
                matrices.method_46416(0.0f, 0.02f, 0.0f);
                matrices.method_22905(0.65f, 0.65f, 0.65f);
            }
            case "fixed" -> {
                matrices.method_46416(0.0f, -0.18f, -0.04f);
                matrices.method_22907(new Quaternionf().rotationY((float) Math.toRadians(180.0)));
                matrices.method_22905(0.95f, 0.95f, 0.95f);
            }
            default -> {
                matrices.method_46416(0.0f, -0.12f, -0.04f);
                matrices.method_22907(new Quaternionf().rotationY((float) Math.toRadians(180.0)));
                matrices.method_22905(0.62f, 0.62f, 0.62f);
            }
        }
        boolean ok = BlenderTimerMesh.render(matrices, consumers, useLight);
        matrices.method_22909();
        return ok;
    }

    @Override
    public class_437 createConfigScreen(class_437 parent) {
        return new TimerConfigScreen(parent, this, config);
    }
}
