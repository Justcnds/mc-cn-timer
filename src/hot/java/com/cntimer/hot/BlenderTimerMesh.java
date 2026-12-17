package com.cntimer.hot;

import com.cntimer.shell.TimerBridge;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_1921;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_4608;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads and renders the Blender-sculpted 60-degree tilted MC-Style Desktop Stopwatch (timer_mc.obj + timer_atlas.png)
 * directly from mc-cn-timer-hot.jar with RenderThread-safe dynamic texture upload.
 */
public final class BlenderTimerMesh {
    private static final String BASE_PATH = "/cntimer_models/";

    private static volatile boolean loadAttempted = false;
    private static volatile boolean loadSuccess = false;
    private static float[] quads; // 4 verts x 8 floats per quad (x,y,z, u,v, nx,ny,nz)
    private static class_2960 atlasTexId;
    private static class_1043 atlasTexObj;
    private static class_2960 whiteTexId;
    private static class_1043 whiteTexObj;
    private static int reloadGen = 0;

    private BlenderTimerMesh() {}

    public static boolean isAvailable() {
        ensureLoaded();
        return loadSuccess;
    }

    public static class_2960 getWhiteTex() {
        ensureLoaded();
        return whiteTexId;
    }

    public static synchronized void ensureLoaded() {
        if (loadAttempted) return;
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.method_1531() == null || !RenderSystem.isOnRenderThread()) {
            return;
        }
        loadAttempted = true;
        try {
            quads = loadObj(BASE_PATH + "timer_mc.obj");
            if (quads == null || quads.length == 0) {
                System.err.println("[CnTimer] Missing timer_mc.obj in hot JAR.");
                return;
            }
            reloadGen++;
            try (InputStream in = BlenderTimerMesh.class.getResourceAsStream(BASE_PATH + "timer_atlas.png")) {
                if (in == null) return;
                class_1011 img = class_1011.method_4309(in);
                atlasTexObj = new class_1043(img);
                atlasTexObj.method_4524();
                atlasTexId = new class_2960(TimerBridge.MOD_ID, "dynamic/timer_atlas_g" + reloadGen);
                mc.method_1531().method_4616(atlasTexId, atlasTexObj);
            }
            class_1011 white = new class_1011(4, 4, true);
            for (int y = 0; y < 4; y++) {
                for (int x = 0; x < 4; x++) white.method_4305(x, y, 0xFFFFFFFF);
            }
            whiteTexObj = new class_1043(white);
            whiteTexObj.method_4524();
            whiteTexId = new class_2960(TimerBridge.MOD_ID, "dynamic/timer_white_g" + reloadGen);
            mc.method_1531().method_4616(whiteTexId, whiteTexObj);

            loadSuccess = true;
            System.out.println("[CnTimer] Loaded Blender 60-deg timer mesh (" + (quads.length / 32) + " quads)");
        } catch (Throwable t) {
            System.err.println("[CnTimer] Failed loading BlenderTimerMesh: " + t.getMessage());
            t.printStackTrace();
            loadSuccess = false;
        }
    }

    public static synchronized void destroyGl() {
        class_310 mc = class_310.method_1551();
        Runnable task = () -> {
            if (atlasTexId != null && mc != null && mc.method_1531() != null) {
                try { mc.method_1531().method_4615(atlasTexId); } catch (Throwable ignored) {}
            }
            if (atlasTexObj != null) {
                try { atlasTexObj.close(); } catch (Throwable ignored) {}
            }
            if (whiteTexId != null && mc != null && mc.method_1531() != null) {
                try { mc.method_1531().method_4615(whiteTexId); } catch (Throwable ignored) {}
            }
            if (whiteTexObj != null) {
                try { whiteTexObj.close(); } catch (Throwable ignored) {}
            }
            atlasTexId = null;
            atlasTexObj = null;
            whiteTexId = null;
            whiteTexObj = null;
            quads = null;
            loadAttempted = false;
            loadSuccess = false;
        };
        if (RenderSystem.isOnRenderThread()) task.run();
        else if (mc != null) mc.execute(task);
    }

    public static boolean render(class_4587 matrices, class_4597 consumers, int light) {
        ensureLoaded();
        if (!loadSuccess || quads == null || atlasTexId == null) return false;
        if (light == 0) light = 0x00E000A0;
        class_4588 vc = consumers.getBuffer(class_1921.method_23572(atlasTexId));
        class_4587.class_4665 entry = matrices.method_23760();
        Matrix4f m = entry.method_23761();
        Matrix3f n = entry.method_23762();
        int lu = light & 0xFFFF;
        int lv = (light >>> 16) & 0xFFFF;
        for (int i = 0; i < quads.length; i += 8) {
            vc.method_22918(m, quads[i], quads[i + 1], quads[i + 2])
                    .method_1336(255, 255, 255, 255)
                    .method_22913(quads[i + 3], quads[i + 4])
                    .method_22922(class_4608.field_21444)
                    .method_22921(lu, lv)
                    .method_23763(n, quads[i + 5], quads[i + 6], quads[i + 7])
                    .method_1344();
        }
        return true;
    }

    private static float[] loadObj(String path) throws Exception {
        try (InputStream in = BlenderTimerMesh.class.getResourceAsStream(path)) {
            if (in == null) return null;
            List<float[]> pos = new ArrayList<>();
            List<float[]> uvs = new ArrayList<>();
            List<float[]> nrm = new ArrayList<>();
            List<Float> out = new ArrayList<>();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    String[] tok = line.split("\\s+");
                    switch (tok[0]) {
                        case "v" -> pos.add(new float[]{Float.parseFloat(tok[1]), Float.parseFloat(tok[2]), Float.parseFloat(tok[3])});
                        case "vt" -> uvs.add(new float[]{Float.parseFloat(tok[1]), Float.parseFloat(tok[2])});
                        case "vn" -> nrm.add(new float[]{Float.parseFloat(tok[1]), Float.parseFloat(tok[2]), Float.parseFloat(tok[3])});
                        case "f" -> {
                            int n = tok.length - 1;
                            if (n == 4) {
                                emitVert(tok[1], pos, uvs, nrm, out);
                                emitVert(tok[2], pos, uvs, nrm, out);
                                emitVert(tok[3], pos, uvs, nrm, out);
                                emitVert(tok[4], pos, uvs, nrm, out);
                            } else if (n == 3) {
                                emitVert(tok[1], pos, uvs, nrm, out);
                                emitVert(tok[2], pos, uvs, nrm, out);
                                emitVert(tok[3], pos, uvs, nrm, out);
                                emitVert(tok[3], pos, uvs, nrm, out);
                            } else if (n > 4) {
                                for (int k = 1; k + 1 < n; k++) {
                                    emitVert(tok[1], pos, uvs, nrm, out);
                                    emitVert(tok[1 + k], pos, uvs, nrm, out);
                                    emitVert(tok[2 + k], pos, uvs, nrm, out);
                                    emitVert(tok[2 + k], pos, uvs, nrm, out);
                                }
                            }
                        }
                    }
                }
            }
            float[] arr = new float[out.size()];
            for (int i = 0; i < arr.length; i++) arr[i] = out.get(i);
            return arr;
        }
    }

    private static void emitVert(String spec, List<float[]> pos, List<float[]> uvs, List<float[]> nrm, List<Float> out) {
        String[] p = spec.split("/");
        int vi = Integer.parseInt(p[0]) - 1;
        int ti = (p.length > 1 && !p[1].isEmpty()) ? Integer.parseInt(p[1]) - 1 : -1;
        int ni = (p.length > 2 && !p[2].isEmpty()) ? Integer.parseInt(p[2]) - 1 : -1;
        float[] v = pos.get(vi);
        float[] t = (ti >= 0 && ti < uvs.size()) ? uvs.get(ti) : new float[]{0f, 0f};
        float[] n = (ni >= 0 && ni < nrm.size()) ? nrm.get(ni) : new float[]{0f, 1f, 0f};
        out.add(v[0]); out.add(v[1]); out.add(v[2]);
        out.add(t[0]); out.add(t[1]);
        out.add(n[0]); out.add(n[1]); out.add(n[2]);
    }
}
