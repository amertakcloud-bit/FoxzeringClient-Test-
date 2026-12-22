package com.foxzeringc.client.module.hud;

import com.foxzeringc.client.FoxzeringClient;
import com.foxzeringc.client.module.HudModule;
import com.foxzeringc.client.module.ModuleManager;
import com.foxzeringc.client.ui.render.AnimationUtil;
import com.foxzeringc.client.ui.render.UiRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;

import java.util.List;

public final class HudRenderer {

    private static final String HUD_EDITOR_SCREEN_CLASS = "com.foxzeringc.client.ui.screen.HudEditorScreen";
    private static final AnimationUtil.FrameTimer FRAME_TIMER = new AnimationUtil.FrameTimer();

    private static boolean callbackRegistered = false;

    private HudRenderer() {
    }

    public static void registerModules(ModuleManager manager) {
        if (manager == null) {
            return;
        }

        manager.register(new FpsModule());
        manager.register(new CpsModule());
        manager.register(new PingModule());
        manager.register(new KeystrokesModule());
        manager.register(new CoordinatesModule());
        manager.register(new DirectionModule());

        manager.register(new ArmorModule());
        manager.register(new PotionModule());
        manager.register(new SessionTimerModule());
        manager.register(new ClockModule());
        manager.register(new ItemDurabilityModule());
        manager.register(new CrosshairModule());
    }

    public static void registerRenderCallback() {
        if (callbackRegistered) {
            return;
        }
        callbackRegistered = true;
        HudElementRegistry.addLast(
                FoxzeringClient.id("hud_overlay"),
                (guiGraphics, deltaTracker) -> renderAll()
        );
    }

    private static void renderAll() {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.gui.hud.isHidden()) {
            return;
        }
        if (client.gui.screen() != null && HUD_EDITOR_SCREEN_CLASS.equals(client.gui.screen().getClass().getName())) {
            return;
        }
        ModuleManager manager = FoxzeringClient.getModuleManager();
        if (manager == null) {
            return;
        }

        int fbW = client.getWindow().getWidth();
        int fbH = client.getWindow().getHeight();
        if (fbW <= 0 || fbH <= 0) {
            return;
        }
        float pixelRatio = fbH >= 1800 ? 2.0f : 1.0f;
        int screenW = Math.max(1, Math.round(fbW / pixelRatio));
        int screenH = Math.max(1, Math.round(fbH / pixelRatio));

        List<HudModule> hudModules = manager.getHudModules();
        boolean anyEnabled = false;
        for (int i = 0, size = hudModules.size(); i < size; i++) {
            if (hudModules.get(i).isEnabled()) {
                anyEnabled = true;
                break;
            }
        }
        if (!anyEnabled) {
            return;
        }

        float dt = FRAME_TIMER.tick();
        UiRenderer ui = UiRenderer.getInstance();
        ui.beginFrame(screenW, screenH, pixelRatio);
        try {
            for (int i = 0, size = hudModules.size(); i < size; i++) {
                HudModule module = hudModules.get(i);
                if (module.isEnabled()) {
                    renderModuleNanoVg(module, ui, screenW, screenH, dt);
                }
            }
        } finally {
            ui.endFrame();
        }
    }

    public static void renderModuleNanoVg(HudModule module, UiRenderer ui, int screenW, int screenH, float dt) {
        if (module instanceof FpsModule m) {
            m.renderNanoVg(ui, screenW, screenH, dt);
        } else if (module instanceof CpsModule m) {
            m.renderNanoVg(ui, screenW, screenH, dt);
        } else if (module instanceof PingModule m) {
            m.renderNanoVg(ui, screenW, screenH, dt);
        } else if (module instanceof KeystrokesModule m) {
            m.renderNanoVg(ui, screenW, screenH, dt);
        } else if (module instanceof CoordinatesModule m) {
            m.renderNanoVg(ui, screenW, screenH, dt);
        } else if (module instanceof DirectionModule m) {
            m.renderNanoVg(ui, screenW, screenH, dt);
        } else if (module instanceof ArmorModule m) {
            m.renderNanoVg(ui, screenW, screenH, dt);
        } else if (module instanceof PotionModule m) {
            m.renderNanoVg(ui, screenW, screenH, dt);
        } else if (module instanceof SessionTimerModule m) {
            m.renderNanoVg(ui, screenW, screenH, dt);
        } else if (module instanceof ClockModule m) {
            m.renderNanoVg(ui, screenW, screenH, dt);
        } else if (module instanceof ItemDurabilityModule m) {
            m.renderNanoVg(ui, screenW, screenH, dt);
        } else if (module instanceof CrosshairModule m) {
            m.renderNanoVg(ui, screenW, screenH, dt);
        }
    }

    public static void renderModulePreview(HudModule module, UiRenderer ui, int screenW, int screenH, float dt) {
        if (module instanceof FpsModule m) {
            m.renderPreview(ui, screenW, screenH, dt);
        } else if (module instanceof CpsModule m) {
            m.renderPreview(ui, screenW, screenH, dt);
        } else if (module instanceof PingModule m) {
            m.renderPreview(ui, screenW, screenH, dt);
        } else if (module instanceof KeystrokesModule m) {
            m.renderPreview(ui, screenW, screenH, dt);
        } else if (module instanceof CoordinatesModule m) {
            m.renderPreview(ui, screenW, screenH, dt);
        } else if (module instanceof DirectionModule m) {
            m.renderPreview(ui, screenW, screenH, dt);
        } else if (module instanceof ArmorModule m) {
            m.renderPreview(ui, screenW, screenH, dt);
        } else if (module instanceof PotionModule m) {
            m.renderPreview(ui, screenW, screenH, dt);
        } else if (module instanceof SessionTimerModule m) {
            m.renderPreview(ui, screenW, screenH, dt);
        } else if (module instanceof ClockModule m) {
            m.renderPreview(ui, screenW, screenH, dt);
        } else if (module instanceof ItemDurabilityModule m) {
            m.renderPreview(ui, screenW, screenH, dt);
        } else if (module instanceof CrosshairModule m) {
            m.renderPreview(ui, screenW, screenH, dt);
        }
    }
}
