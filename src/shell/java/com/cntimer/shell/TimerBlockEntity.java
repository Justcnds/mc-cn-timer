package com.cntimer.shell;

import net.minecraft.class_2338;
import net.minecraft.class_2487;
import net.minecraft.class_2586;
import net.minecraft.class_2596;
import net.minecraft.class_2602;
import net.minecraft.class_2622;
import net.minecraft.class_2680;

/**
 * Authoritative millisecond-accurate stopwatch BlockEntity.
 * Syncs (running, elapsedMs) to all clients; clients smoothly interpolate every render frame
 * using local monotonic nanoTime so the 00:00:00 readout ticks at buttery 60+ FPS!
 */
public class TimerBlockEntity extends class_2586 {
    private boolean running = false;
    private long accumulatedMs = 0L;
    private long serverStartWallMs = 0L;
    private long clientSyncNano = 0L;

    public TimerBlockEntity(class_2338 pos, class_2680 state) {
        super(TimerBridge.BE_TIMER, pos, state);
    }

    public boolean isRunning() {
        return running;
    }

    public long getLiveElapsedMs() {
        if (!running) return Math.max(0L, accumulatedMs);
        if (this.field_11863 != null && this.field_11863.field_9236) {
            long deltaMs = (clientSyncNano > 0L) ? Math.max(0L, (System.nanoTime() - clientSyncNano) / 1_000_000L) : 0L;
            return Math.max(0L, accumulatedMs + deltaMs);
        }
        long deltaMs = (serverStartWallMs > 0L) ? Math.max(0L, System.currentTimeMillis() - serverStartWallMs) : 0L;
        return Math.max(0L, accumulatedMs + deltaMs);
    }

    public boolean toggleRunningServer() {
        long now = System.currentTimeMillis();
        if (running) {
            if (serverStartWallMs > 0L) {
                accumulatedMs = Math.max(0L, accumulatedMs + Math.max(0L, now - serverStartWallMs));
            }
            running = false;
            serverStartWallMs = 0L;
        } else {
            running = true;
            serverStartWallMs = now;
        }
        syncToClients();
        return running;
    }

    public void resetServer() {
        running = false;
        accumulatedMs = 0L;
        serverStartWallMs = 0L;
        syncToClients();
    }

    private void syncToClients() {
        this.method_5431(); // markDirty
        if (this.field_11863 != null && !this.field_11863.field_9236) {
            class_2680 st = this.method_11010();
            this.field_11863.method_8413(this.field_11867, st, st, 3);
        }
    }

    @Override
    protected void method_11007(class_2487 nbt) {
        super.method_11007(nbt);
        nbt.method_10556("Running", running);
        nbt.method_10544("ElapsedMs", getLiveElapsedMs());
    }

    @Override
    public void method_11014(class_2487 nbt) {
        super.method_11014(nbt);
        this.running = nbt.method_10577("Running");
        this.accumulatedMs = Math.max(0L, nbt.method_10537("ElapsedMs"));
        if (this.running) {
            this.serverStartWallMs = System.currentTimeMillis();
            this.clientSyncNano = System.nanoTime();
        } else {
            this.serverStartWallMs = 0L;
            this.clientSyncNano = 0L;
        }
    }

    @Override
    public class_2487 method_16887() {
        return this.method_38244();
    }

    @Override
    public class_2596<class_2602> method_38235() {
        return class_2622.method_38585(this);
    }
}
