package com.cntimer.shell.mixin;

import com.cntimer.shell.TimerBridge;
import com.cntimer.shell.TimerHotEngine;
import com.cntimer.shell.TimerHubCompat;
import net.minecraft.class_1087;
import net.minecraft.class_1799;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_811;
import net.minecraft.class_918;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = class_918.class, remap = false)
public abstract class TimerItemRendererMixin {

    @Inject(
            method = "method_23179(Lnet/minecraft/class_1799;Lnet/minecraft/class_811;ZLnet/minecraft/class_4587;Lnet/minecraft/class_4597;IILnet/minecraft/class_1087;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void cntimer$renderBlenderTimerItem(class_1799 stack, class_811 renderMode, boolean leftHanded,
                                                class_4587 matrices, class_4597 vertexConsumers,
                                                int light, int overlay, class_1087 model, CallbackInfo ci) {
        if (!TimerHubCompat.isEnabled(TimerBridge.MOD_ID)) return;
        if (stack == null || stack.method_7960() || stack.method_7909() != TimerBridge.ITEM_TIMER) return;
        TimerHotEngine e = TimerBridge.getEngine();
        if (e != null && e.renderTimerItem3D(stack, renderMode, leftHanded, matrices, vertexConsumers, light)) {
            ci.cancel();
        }
    }
}
