package com.cntimer.shell;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public final class TimerModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            TimerHotEngine e = TimerBridge.getEngine();
            return (e != null) ? e.createConfigScreen(parent) : null;
        };
    }
}
