package com.foxzeringc.client.module.qol;

import com.foxzeringc.client.module.ModuleManager;

public final class QolRegistry {

    private QolRegistry() {
    }

    public static void registerModules(ModuleManager manager) {
        if (manager == null) {
            return;
        }
        manager.register(new ToggleSprintModule());
        manager.register(new ZoomModule());
        ToggleSprintModule.registerHudCallback();
    }
}
