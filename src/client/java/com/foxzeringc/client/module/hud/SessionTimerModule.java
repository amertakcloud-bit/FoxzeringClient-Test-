package com.foxzeringc.client.module.hud;

import com.foxzeringc.client.module.HudModule;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;

public class SessionTimerModule extends HudModule {

    private static final float FONT_SIZE = 12.0f;
    private static final String PREVIEW_TEXT = "SESSION  14:32";

    private final Setting.BoolSetting pausedSetting;
    private final Setting.BoolSetting showHoursSetting;

    private final StringBuilder sb = new StringBuilder(20);
    private boolean inWorld = false;
    private long elapsedMillis = 0L;
    private long lastTickMs = 0L;
    private long lastFormattedSeconds = -1L;
    private boolean lastShowHours = false;
    private String cachedText = "SESSION  00:00";

    public SessionTimerModule() {
        super("session_timer", "Session Timer", "Displays elapsed play time since joining a world");
        setPosition(0.02, 0.10);

        this.pausedSetting = registerSetting(Setting.bool(
                "paused", "Paused", "Pause the session timer", false));
        this.showHoursSetting = registerSetting(Setting.bool(
                "show_hours", "Always Show Hours", "Format time as HH:MM:SS even under one hour", false));

        setDimensions(112, 20);
    }

    public void resetTimer() {
        elapsedMillis = 0L;
        lastTickMs = System.currentTimeMillis();
        lastFormattedSeconds = -1L;
        updateFormattedText(0L);
    }

    @Override
    public void tick(Minecraft client) {
        if (client.level == null) {
            inWorld = false;
            lastTickMs = 0L;
            return;
        }

        long now = System.currentTimeMillis();
        if (!inWorld) {
            inWorld = true;
            resetTimer();
            return;
        }

        if (!pausedSetting.getValue() && lastTickMs > 0L) {
            long delta = now - lastTickMs;
            if (delta > 0L && delta < 5000L) {
                elapsedMillis += delta;
            }
        }
        lastTickMs = now;

        long totalSeconds = elapsedMillis / 1000L;
        boolean showHours = showHoursSetting.getValue();
        if (totalSeconds != lastFormattedSeconds || showHours != lastShowHours) {
            lastFormattedSeconds = totalSeconds;
            lastShowHours = showHours;
            updateFormattedText(totalSeconds);
        }
    }

    private void updateFormattedText(long totalSeconds) {
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;

        sb.setLength(0);
        sb.append("SESSION  ");
        if (hours > 0L || showHoursSetting.getValue()) {
            if (hours < 10L) {
                sb.append('0');
            }
            sb.append(hours).append(':');
        }
        if (minutes < 10L) {
            sb.append('0');
        }
        sb.append(minutes).append(':');
        if (seconds < 10L) {
            sb.append('0');
        }
        sb.append(seconds);
        cachedText = sb.toString();
    }

    public void renderNanoVg(UiRenderer ui, int screenW, int screenH, float dt) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        renderTextBox(ui, screenW, screenH, cachedText);
    }

    public void renderPreview(UiRenderer ui, int screenW, int screenH, float dt) {
        String text = (Minecraft.getInstance().level != null) ? cachedText : PREVIEW_TEXT;
        renderTextBox(ui, screenW, screenH, text);
    }

    private void renderTextBox(UiRenderer ui, int screenW, int screenH, String text) {
        int pad = getPadding();
        float textW = ui.measureText(FontManager.MONO_MEDIUM, FONT_SIZE, text);
        int baseW = Math.max(64, Math.round(textW) + pad * 2);
        int baseH = Math.round(FONT_SIZE) + pad * 2;
        setDimensions(baseW, baseH);

        float x = getScreenX(screenW);
        float y = getScreenY(screenH);
        float scale = (float) getScale();

        if (Float.compare(scale, 1.0f) != 0) {
            ui.pushTransform(1.0f, scale, x, y);
        }

        int alpha = (int) Math.round(getBackgroundOpacity() * 255.0) & 0xFF;
        if (alpha > 0) {
            int fill = (alpha << 24) | (getBackgroundColor() & 0x00FFFFFF);
            ui.drawRoundedRect(x, y, baseW, baseH, 4.0f, fill);
        }
        if (isShowBorder()) {
            ui.drawRoundedRectOutline(x, y, baseW, baseH, 4.0f, 1.0f, Theme.getActive().border());
        }

        ui.drawText(FontManager.MONO_MEDIUM, FONT_SIZE, x + pad, y + baseH * 0.5f,
                text, getTextColor(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        if (Float.compare(scale, 1.0f) != 0) {
            ui.popTransform();
        }
    }
}
