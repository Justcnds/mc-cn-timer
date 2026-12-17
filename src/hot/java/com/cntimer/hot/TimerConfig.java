package com.cntimer.hot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class TimerConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public float digitScale = 1.0f;         // 0.70 .. 1.30
    public float soundVolume = 0.75f;       // 0.00 .. 1.00
    public int ledColorMode = 0;            // 0 = 翠绿LED, 1 = 冰蓝LED, 2 = 琥珀金, 3 = 纯白OLED
    public boolean playSounds = true;
    public boolean showStatusDot = true;
    public boolean leftClickReset = true;
    public boolean showActionbarHint = false;

    public void clampAll() {
        digitScale = Math.max(0.70f, Math.min(1.30f, digitScale));
        soundVolume = Math.max(0.0f, Math.min(1.0f, soundVolume));
        ledColorMode = Math.max(0, Math.min(3, ledColorMode));
    }

    public int getRunningDigitColor() {
        return switch (ledColorMode) {
            case 1 -> 0xFF5CE6FF; // 冰蓝 LED
            case 2 -> 0xFFFFC857; // 琥珀金
            case 3 -> 0xFFF4F7FC; // 纯白 OLED
            default -> 0xFF52F5A8; // 翠绿 LED
        };
    }

    public int getPausedDigitColor() {
        return switch (ledColorMode) {
            case 1 -> 0xFF8CB8CC;
            case 2 -> 0xFFD4A85C;
            case 3 -> 0xFFBCC4D1;
            default -> 0xFF9AC9B2;
        };
    }

    public static Path getFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("cntimer").resolve("config.json");
    }

    public static TimerConfig load() {
        Path p = getFile();
        if (Files.isRegularFile(p)) {
            try {
                TimerConfig c = GSON.fromJson(Files.readString(p, StandardCharsets.UTF_8), TimerConfig.class);
                if (c != null) {
                    c.clampAll();
                    return c;
                }
            } catch (Throwable ignored) {}
        }
        TimerConfig def = new TimerConfig();
        def.save();
        return def;
    }

    public void save() {
        clampAll();
        try {
            Path p = getFile();
            Files.createDirectories(p.getParent());
            Files.writeString(p, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (Throwable ignored) {}
    }
}
