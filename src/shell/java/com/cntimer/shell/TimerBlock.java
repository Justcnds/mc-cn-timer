package com.cntimer.shell;

import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1657;
import net.minecraft.class_1750;
import net.minecraft.class_1922;
import net.minecraft.class_1937;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2343;
import net.minecraft.class_2350;
import net.minecraft.class_2383;
import net.minecraft.class_2464;
import net.minecraft.class_2586;
import net.minecraft.class_265;
import net.minecraft.class_2680;
import net.minecraft.class_2689;
import net.minecraft.class_2753;
import net.minecraft.class_3726;
import net.minecraft.class_3965;
import net.minecraft.class_4970;

/**
 * Placeable 60-degree tilted MC-Style Desktop Stopwatch Block.
 *  - Right-click: Start / Pause
 *  - Left-click (standing): Reset to 00:00:00
 *  - Shift + Left-click: Break & pick up
 */
public class TimerBlock extends class_2248 implements class_2343 {
    public static final class_2753 FACING = class_2383.field_11177;

    private static final class_265 SHAPE_NS = class_2248.method_9541(1.5, 0.0, 3.0, 14.5, 8.0, 13.0);
    private static final class_265 SHAPE_EW = class_2248.method_9541(3.0, 0.0, 1.5, 13.0, 8.0, 14.5);

    public TimerBlock(class_4970.class_2251 settings) {
        super(settings);
        this.method_9590(this.field_10647.method_11664().method_11657(FACING, class_2350.field_11043));
    }

    @Override
    protected void method_9515(class_2689.class_2690<class_2248, class_2680> builder) {
        builder.method_11667(FACING);
    }

    @Override
    public class_2680 method_9605(class_1750 ctx) {
        class_2350 dir = ctx.method_8042().method_10153();
        return this.method_9564().method_11657(FACING, dir);
    }

    @Override
    public class_265 method_9530(class_2680 state, class_1922 world, class_2338 pos, class_3726 context) {
        class_2350 dir = state.method_11654(FACING);
        return (dir == class_2350.field_11034 || dir == class_2350.field_11039) ? SHAPE_EW : SHAPE_NS;
    }

    @Override
    public class_2464 method_9604(class_2680 state) {
        return class_2464.field_11455; // Rendered via TimerBlockEntityRenderer (3D Blender model + glowing 00:00:00!)
    }

    @Override
    public class_2586 method_10123(class_2338 pos, class_2680 state) {
        return new TimerBlockEntity(pos, state);
    }

    @Override
    public class_1269 method_9534(class_2680 state, class_1937 world, class_2338 pos,
                                  class_1657 player, class_1268 hand, class_3965 hit) {
        if (!TimerHubCompat.isEnabled(TimerBridge.MOD_ID)) return class_1269.field_5811;
        TimerHotEngine e = TimerBridge.getEngine();
        if (e != null) {
            return e.onTimerBlockUse(state, world, pos, player, hand);
        }
        return class_1269.field_5811;
    }
}
