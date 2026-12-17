package com.cntimer.shell;

import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_5614;
import net.minecraft.class_827;

public class TimerBlockEntityRenderer implements class_827<TimerBlockEntity> {
    public TimerBlockEntityRenderer(class_5614.class_5615 ctx) {}

    @Override
    public void method_3569(TimerBlockEntity entity, float tickDelta,
                            class_4587 matrices, class_4597 vertexConsumers, int light, int overlay) {
        TimerHotEngine e = TimerBridge.getEngine();
        if (e != null) {
            e.renderTimerBlock(entity, tickDelta, matrices, vertexConsumers, light, overlay);
        }
    }
}
