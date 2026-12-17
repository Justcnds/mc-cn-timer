package com.cntimer.hot;

import com.cntimer.shell.TimerBridge;
import com.cntimer.shell.TimerHubCompat;
import net.minecraft.class_2561;
import net.minecraft.class_332;
import net.minecraft.class_437;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Custom Pixel-Art Configuration Screen for Desktop Stopwatch Timer ("桌面计时器").
 * Follows CN Fabric Mod Standard:
 *  - Custom darkroom aesthetic (zero raw vanilla gray buttons)
 *  - 210ms cubic ease-out open animation
 *  - Bidirectional master toggle synced with F9 Hub (or standalone)
 *  - Bidirectional draggable sliders + independent checkboxes + secondary sub-page.
 */
public final class TimerConfigScreen extends class_437 {
    private static final String[] LED_NAMES = {"翠绿 LED", "冰蓝 LED", "琥珀金", "纯白 OLED"};

    private final class_437 parent;
    private final TimerHotEngineImpl engine;
    private final TimerConfig cfg;
    private final long openMs = System.currentTimeMillis();
    private boolean inSubPage = false;

    private final Slider sDigitScale;
    private final Slider sVolume;
    private Slider dragging = null;

    public TimerConfigScreen(class_437 parent, TimerHotEngineImpl engine, TimerConfig cfg) {
        super(class_2561.method_43470("桌面计时器 · 配置"));
        this.parent = parent;
        this.engine = engine;
        this.cfg = cfg;
        this.sDigitScale = new Slider("屏幕数字缩放", 0.70f, 1.30f, 0.05f, cfg.digitScale,
                v -> Math.round(v * 100f) + "%", v -> { cfg.digitScale = v; cfg.save(); });
        this.sVolume = new Slider("按键提示音音量", 0.0f, 1.0f, 0.05f, cfg.soundVolume,
                v -> Math.round(v * 100f) + "%", v -> { cfg.soundVolume = v; cfg.save(); });
    }

    @Override
    public boolean method_25421() { return false; }

    private int pw() { return 340; }
    private int ph() { return 244; }
    private int px() { return (this.field_22789 - pw()) / 2; }
    private int py() { return (this.field_22790 - ph()) / 2; }

    private static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void drawBox(class_332 ctx, int x, int y, int w, int h, int bg, int bd) {
        ctx.method_25294(x, y, x + w, y + h, bg);
        ctx.method_25294(x, y, x + w, y + 1, bd);
        ctx.method_25294(x, y + h - 1, x + w, y + h, bd);
        ctx.method_25294(x, y, x + 1, y + h, bd);
        ctx.method_25294(x + w - 1, y, x + w, y + h, bd);
    }

    private void drawBtn(class_332 ctx, int x, int y, int w, int h, String label, int style, boolean hov) {
        int bg, bd, tc;
        if (style == 1) { // Emerald active
            bg = hov ? 0xFF1F543D : 0xFF173D2D;
            bd = hov ? 0xFF52F5A8 : 0xFF34A874;
            tc = 0xFFE8FFF4;
        } else if (style == 2) { // Crimson off
            bg = hov ? 0xFF5C2224 : 0xFF3D191B;
            bd = hov ? 0xFFE86666 : 0xFFA33E42;
            tc = 0xFFFFEAEA;
        } else if (style == 3) { // Primary light
            bg = hov ? 0xFFFFFFFF : 0xFFEAECEF;
            bd = 0xFFFFFFFF;
            tc = 0xFF101319;
        } else {
            bg = hov ? 0xFF212736 : 0xFF151922;
            bd = hov ? 0xFF47536B : 0xFF282F3D;
            tc = hov ? 0xFFF2F4F8 : 0xFF9BA4B5;
        }
        drawBox(ctx, x, y, w, h, bg, bd);
        int tw = this.field_22793.method_1727(label);
        ctx.method_25303(this.field_22793, label, x + (w - tw) / 2, y + (h - 8) / 2, tc);
    }

    private void drawCheckbox(class_332 ctx, int x, int y, int w, String label, boolean on, boolean hov) {
        drawBox(ctx, x, y + 1, 12, 12, on ? 0xFF1C4E39 : 0xFF12161F, hov ? 0xFF6B7C99 : (on ? 0xFF4CD696 : 0xFF31394A));
        if (on) {
            ctx.method_25303(this.field_22793, "✓", x + 3, y + 3, 0xFF7BFFBE);
        }
        ctx.method_25303(this.field_22793, label, x + 18, y + 3, hov ? 0xFFFFFFFF : 0xFFD2D8E4);
    }

    @Override
    public void method_25394(class_332 ctx, int mx, int my, float delta) {
        ctx.method_25294(0, 0, this.field_22789, this.field_22790, 0xAA06080C);
        int x = px(), y = py(), w = pw(), h = ph();

        float t = Math.max(0f, Math.min(1f, (System.currentTimeMillis() - openMs) / 210.0f));
        float ease = 1f - (1f - t) * (1f - t) * (1f - t);
        float sc = 0.92f + 0.08f * ease;

        ctx.method_51448().method_22903();
        if (sc < 0.999f) {
            float cx = x + w * 0.5f, cy = y + h * 0.5f;
            ctx.method_51448().method_46416(cx, cy, 0f);
            ctx.method_51448().method_22905(sc, sc, 1f);
            ctx.method_51448().method_46416(-cx, -cy, 0f);
        }

        drawBox(ctx, x, y, w, h, 0xF00D1016, 0xFF2A3140);
        ctx.method_25294(x + 1, y + 28, x + w - 1, y + 29, 0xFF222835);
        ctx.method_25294(x + 12, y + 12, x + 16, y + 16, cfg.getRunningDigitColor());
        ctx.method_25303(this.field_22793, inSubPage ? "桌面计时器 · 高级显示设置" : "桌面计时器 · 主控配置", x + 22, y + 10, 0xFFF2F4F8);

        if (!inSubPage) {
            boolean enabled = TimerHubCompat.isEnabled(TimerBridge.MOD_ID);
            String toggleTxt = enabled
                    ? (TimerHubCompat.isHubLoaded() ? "● 模组总开关：已开启（与 F9 双向同步）" : "● 模组总开关：已开启（独立运行）")
                    : "○ 模组总开关：已关闭（点击启用）";
            drawBtn(ctx, x + 14, y + 36, w - 28, 22, toggleTxt, enabled ? 1 : 2, hit(mx, my, x + 14, y + 36, w - 28, 22));

            int cy = y + 66;
            sDigitScale.render(ctx, x + 16, cy, w - 32, mx, my);
            cy += 34;
            sVolume.render(ctx, x + 16, cy, w - 32, mx, my);
            cy += 36;

            // LED Color selector pills (4 choices)
            ctx.method_25303(this.field_22793, "数字显示配色", x + 16, cy, 0xFF9BA4B5);
            cy += 12;
            int gap = 4, bw = (w - 32 - gap * 3) / 4;
            for (int i = 0; i < 4; i++) {
                int bx = x + 16 + i * (bw + gap);
                drawBtn(ctx, bx, cy, bw, 18, LED_NAMES[i], cfg.ledColorMode == i ? 1 : 0, hit(mx, my, bx, cy, bw, 18));
            }
            cy += 24;

            drawBtn(ctx, x + 14, cy, w - 28, 20, "⚙ 交互与显示细节开关...  >", 0, hit(mx, my, x + 14, cy, w - 28, 20));
        } else {
            int cy = y + 42;
            drawCheckbox(ctx, x + 18, cy, w - 36, "左键点击计时器直接归零（潜行左键破坏）", cfg.leftClickReset, hit(mx, my, x + 18, cy, w - 36, 15));
            cy += 22;
            drawCheckbox(ctx, x + 18, cy, w - 36, "显示右上角运行/暂停发光状态指示灯", cfg.showStatusDot, hit(mx, my, x + 18, cy, w - 36, 15));
            cy += 22;
            drawCheckbox(ctx, x + 18, cy, w - 36, "启停与归零时播放清脆按键提示音", cfg.playSounds, hit(mx, my, x + 18, cy, w - 36, 15));
            cy += 34;
            drawBtn(ctx, x + 16, cy, 120, 20, "◀ 返回主配置页", 0, hit(mx, my, x + 16, cy, 120, 20));
            drawBtn(ctx, x + 144, cy, 100, 20, "恢复默认设置", 2, hit(mx, my, x + 144, cy, 100, 20));
        }

        int by = y + h - 28;
        ctx.method_25303(this.field_22793, "§7右键启停 · 左键归零 · 潜行左键收回", x + 14, by + 6, 0xFF7D8699);
        drawBtn(ctx, x + w - 82, by, 68, 20, "保存关闭", 3, hit(mx, my, x + w - 82, by, 68, 20));
        ctx.method_51448().method_22909();
    }

    @Override
    public boolean method_25402(double mx, double my, int button) {
        if (button != 0) return super.method_25402(mx, my, button);
        int x = px(), y = py(), w = pw(), h = ph();
        int by = y + h - 28;
        if (hit(mx, my, x + w - 82, by, 68, 20)) {
            cfg.save();
            if (this.field_22787 != null) this.field_22787.method_1507(parent);
            return true;
        }
        if (!inSubPage) {
            if (hit(mx, my, x + 14, y + 36, w - 28, 22)) {
                engine.toggleModBidirectionalFromUi(!TimerHubCompat.isEnabled(TimerBridge.MOD_ID));
                return true;
            }
            if (sDigitScale.mouseClicked(mx, my)) { dragging = sDigitScale; return true; }
            if (sVolume.mouseClicked(mx, my)) { dragging = sVolume; return true; }
            int cy = y + 66 + 34 + 36 + 12;
            int gap = 4, bw = (w - 32 - gap * 3) / 4;
            for (int i = 0; i < 4; i++) {
                int bx = x + 16 + i * (bw + gap);
                if (hit(mx, my, bx, cy, bw, 18)) {
                    cfg.ledColorMode = i;
                    cfg.save();
                    return true;
                }
            }
            cy += 24;
            if (hit(mx, my, x + 14, cy, w - 28, 20)) {
                inSubPage = true;
                return true;
            }
        } else {
            int cy = y + 42;
            if (hit(mx, my, x + 18, cy, w - 36, 15)) { cfg.leftClickReset = !cfg.leftClickReset; cfg.save(); return true; }
            cy += 22;
            if (hit(mx, my, x + 18, cy, w - 36, 15)) { cfg.showStatusDot = !cfg.showStatusDot; cfg.save(); return true; }
            cy += 22;
            if (hit(mx, my, x + 18, cy, w - 36, 15)) { cfg.playSounds = !cfg.playSounds; cfg.save(); return true; }
            cy += 34;
            if (hit(mx, my, x + 16, cy, 120, 20)) { inSubPage = false; return true; }
            if (hit(mx, my, x + 144, cy, 100, 20)) {
                TimerConfig def = new TimerConfig();
                cfg.digitScale = def.digitScale;
                cfg.soundVolume = def.soundVolume;
                cfg.ledColorMode = def.ledColorMode;
                cfg.playSounds = def.playSounds;
                cfg.showStatusDot = def.showStatusDot;
                cfg.leftClickReset = def.leftClickReset;
                cfg.showActionbarHint = def.showActionbarHint;
                cfg.save();
                sDigitScale.value = cfg.digitScale;
                sVolume.value = cfg.soundVolume;
                return true;
            }
        }
        return super.method_25402(mx, my, button);
    }

    @Override
    public boolean method_25403(double mx, double my, int button, double dx, double dy) {
        if (dragging != null) return dragging.mouseDragged(mx);
        return super.method_25403(mx, my, button, dx, dy);
    }

    @Override
    public boolean method_25406(double mx, double my, int button) {
        dragging = null;
        return super.method_25406(mx, my, button);
    }

    private final class Slider {
        final String label;
        final float min, max, step;
        float value;
        final Function<Float, String> fmt;
        final Consumer<Float> onChange;
        int x, y, w;

        Slider(String label, float min, float max, float step, float initial,
               Function<Float, String> fmt, Consumer<Float> onChange) {
            this.label = label;
            this.min = min;
            this.max = max;
            this.step = step;
            this.value = initial;
            this.fmt = fmt;
            this.onChange = onChange;
        }

        void render(class_332 ctx, int sx, int sy, int sw, int mx, int my) {
            this.x = sx; this.y = sy; this.w = sw;
            ctx.method_25303(TimerConfigScreen.this.field_22793, label, sx, sy, 0xFFCBD2DF);
            String valStr = fmt.apply(value);
            int vw = TimerConfigScreen.this.field_22793.method_1727(valStr);
            ctx.method_25303(TimerConfigScreen.this.field_22793, valStr, sx + sw - vw, sy, 0xFF52F5A8);

            int rowY = sy + 12;
            int btnW = 14;
            drawBtn(ctx, sx, rowY, btnW, 13, "-", 0, hit(mx, my, sx, rowY, btnW, 13));
            drawBtn(ctx, sx + sw - btnW, rowY, btnW, 13, "+", 0, hit(mx, my, sx + sw - btnW, rowY, btnW, 13));

            int tx = sx + btnW + 5;
            int tw = Math.max(20, sw - (btnW + 5) * 2);
            ctx.method_25294(tx, rowY + 5, tx + tw, rowY + 8, 0xFF1F2533);
            float ratio = Math.max(0f, Math.min(1f, (value - min) / Math.max(1e-5f, max - min)));
            int fillW = Math.round(tw * ratio);
            ctx.method_25294(tx, rowY + 5, tx + fillW, rowY + 8, 0xFF4CD696);
            int kx = tx + fillW - 3;
            ctx.method_25294(kx, rowY + 2, kx + 6, rowY + 11, 0xFFF2F4F8);
        }

        boolean mouseClicked(double mx, double my) {
            int rowY = y + 12;
            if (my < rowY - 1 || my > rowY + 14) return false;
            if (mx >= x && mx < x + 14) { set(value - step); return true; }
            if (mx >= x + w - 14 && mx <= x + w) { set(value + step); return true; }
            int tx = x + 19, tw = Math.max(20, w - 38);
            if (mx >= tx - 4 && mx <= tx + tw + 4) { updateFromX(mx, tx, tw); return true; }
            return false;
        }

        boolean mouseDragged(double mx) {
            int tx = x + 19, tw = Math.max(20, w - 38);
            updateFromX(mx, tx, tw);
            return true;
        }

        private void updateFromX(double mx, int tx, int tw) {
            double r = Math.max(0.0, Math.min(1.0, (mx - tx) / Math.max(1.0, tw)));
            float raw = (float) (min + r * (max - min));
            if (step > 0f) raw = min + Math.round((raw - min) / step) * step;
            set(raw);
        }

        private void set(float v) {
            float clamped = Math.max(min, Math.min(max, v));
            if (Math.abs(clamped - value) > 1e-5f) {
                value = clamped;
                onChange.accept(value);
            }
        }
    }
}
