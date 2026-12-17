package com.cntimer.shell.mixin;

import com.cntimer.shell.TimerBridge;
import net.minecraft.class_312;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Captures the exact hardware-level System.nanoTime() when the right mouse button is pressed
 * (before Minecraft's 20 TPS / 50ms client tick polling loop), giving true 1ms stopwatch precision!
 */
@Mixin(value = class_312.class, remap = false)
public abstract class TimerMouseMixin {

    @Inject(method = "method_1601(JIII)V", at = @At("HEAD"))
    private void cntimer$recordRawRightClickNano(long window, int button, int action, int mods, CallbackInfo ci) {
        if (button == 1 && action == 1) { // GLFW_MOUSE_BUTTON_RIGHT && GLFW_PRESS
            TimerBridge.LAST_RAW_RIGHT_CLICK_NANO = System.nanoTime();
        }
    }
}
