package com.foxzeringc.client.module.qol;

import com.foxzeringc.client.FoxzeringClient;
import com.foxzeringc.client.module.Module;
import com.foxzeringc.client.module.ModuleManager;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;

public final class ToggleSprintModule extends Module {

    private static final String HUD_EDITOR_SCREEN_CLASS = "com.foxzeringc.client.ui.screen.HudEditorScreen";
    private static final String HUD_TEXT = "[Sprinting (Toggled)]";
    private static final float FONT_SIZE = 11.0f;
    private static final float PADDING_X = 7.0f;
    private static final float PADDING_Y = 4.0f;
    private static final float CORNER_RADIUS = 4.0f;

    private static boolean hudCallbackRegistered = false;

    private final Setting.BoolSetting showHudIndicator;
    private final Setting.BoolSetting persistAcrossWorlds;

    private boolean wasInWorld = false;

    public ToggleSprintModule() {
        super("toggle_sprint", "Toggle Sprint", "Automatically holds sprint without needing to hold the sprint key.", Category.QOL);

        this.showHudIndicator = registerSetting(Setting.bool(
                "show_hud_indicator",
                "Show HUD Indicator",
                "Display [Sprinting (Toggled)] indicator on the HUD while active",
                true
        ));
        this.persistAcrossWorlds = registerSetting(Setting.bool(
                "persist_across_worlds",
                "Persist Across Worlds",
                "Keep Toggle Sprint enabled when leaving or switching worlds",
                true
        ));
    }

    public boolean isShowHudIndicator() {
        return showHudIndicator.getValue();
    }

    public boolean isPersistAcrossWorlds() {
        return persistAcrossWorlds.getValue();
    }

    @Override
    protected void onDisable() {
        wasInWorld = false;
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.options != null) {
            client.options.keySprint.setDown(false);
        }
    }

    @Override
    public void tick(Minecraft client) {
        if (client == null || client.options == null) {
            return;
        }
        if (client.player == null) {
            if (wasInWorld && !persistAcrossWorlds.getValue()) {
                setEnabled(false);
                return;
            }
            wasInWorld = false;
            client.options.keySprint.setDown(false);
            return;
        }

        wasInWorld = true;
        boolean shouldHoldSprint = client.gui.screen() == null && !client.player.isShiftKeyDown();
        client.options.keySprint.setDown(shouldHoldSprint);
    }

    public static void registerHudCallback() {
        if (hudCallbackRegistered) {
            return;
        }
        hudCallbackRegistered = true;
        HudElementRegistry.addLast(
                FoxzeringClient.id("toggle_sprint_hud"),
                (guiGraphics, deltaTracker) -> renderHudIndicator()
        );
    }

    private static void renderHudIndicator() {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.gui.hud.isHidden() || client.player == null) {
            return;
        }
        if (client.gui.screen() != null && HUD_EDITOR_SCREEN_CLASS.equals(client.gui.screen().getClass().getName())) {
            return;
        }
        ModuleManager manager = FoxzeringClient.getModuleManager();
        if (manager == null) {
            return;
        }
        Module module = manager.getByIdOrNull("toggle_sprint");
        if (!(module instanceof ToggleSprintModule toggleSprint)
                || !toggleSprint.isEnabled()
                || !toggleSprint.isShowHudIndicator()) {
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

        UiRenderer ui = UiRenderer.getInstance();
        ui.beginFrame(screenW, screenH, pixelRatio);
        try {
            Theme.ThemePreset theme = Theme.getActive();
            float textW = ui.measureText(FontManager.MONO_MEDIUM, FONT_SIZE, HUD_TEXT);
            float boxW = textW + PADDING_X * 2.0f;
            float boxH = FONT_SIZE + PADDING_Y * 2.0f;
            float x = 12.0f;
            float y = screenH - boxH - 12.0f;

            int bgColor = (0xC0 << 24) | (theme.surface() & 0x00FFFFFF);
            ui.drawRoundedRect(x, y, boxW, boxH, CORNER_RADIUS, bgColor);
            ui.drawRoundedRectOutline(x, y, boxW, boxH, CORNER_RADIUS, 1.0f, theme.border());
            ui.drawText(
                    FontManager.MONO_MEDIUM,
                    FONT_SIZE,
                    x + PADDING_X,
                    y + boxH * 0.5f,
                    HUD_TEXT,
                    theme.textPrimary(),
                    UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE
            );
        } finally {
            ui.endFrame();
        }
    }
}
