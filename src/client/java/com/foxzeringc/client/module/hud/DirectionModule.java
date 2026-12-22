package com.foxzeringc.client.module.hud;

import com.foxzeringc.client.module.HudModule;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

public final class DirectionModule extends HudModule {

    private static final String[] DIRECTIONS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

    private static final float FONT_SIZE = 12.0f;
    private static final float TEXT_HEIGHT = 12.0f;
    private static final float CORNER_RADIUS = 4.0f;

    private final Setting.BoolSetting showYaw;

    private int cachedDirIndex = -1;
    private int cachedYawInt = Integer.MIN_VALUE;
    private boolean cachedShowYaw = true;
    private String cachedText = "N (180\u00B0)";
    private float cachedTextWidth = -1.0f;

    public DirectionModule() {
        super("direction", "Direction", "Displays cardinal/intercardinal facing direction and yaw angle.");
        setPosition(0.45, 0.02);
        this.showYaw = registerSetting(Setting.bool(
                "show_yaw",
                "Show Yaw",
                "Display numeric yaw angle alongside direction",
                true
        ));
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, float partialTick) {

    }

    public void renderNanoVg(UiRenderer ui, int screenW, int screenH, float dt) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return;
        }

        float yaw = Mth.wrapDegrees(client.player.getYRot());
        float normalized = (yaw % 360.0f + 360.0f) % 360.0f;
        int dirIndex = Math.round(normalized / 45.0f) & 7;
        int yawInt = Math.round(yaw);
        boolean yawEnabled = showYaw.getValue();

        if (dirIndex != cachedDirIndex || (yawEnabled && yawInt != cachedYawInt)
                || yawEnabled != cachedShowYaw || cachedTextWidth < 0.0f) {
            cachedDirIndex = dirIndex;
            cachedYawInt = yawInt;
            cachedShowYaw = yawEnabled;
            cachedText = yawEnabled
                    ? DIRECTIONS[dirIndex] + " (" + yawInt + "\u00B0)"
                    : DIRECTIONS[dirIndex];
            cachedTextWidth = ui.measureText(FontManager.MONO_MEDIUM, FONT_SIZE, cachedText);
        }

        drawBox(ui, screenW, screenH, cachedText, cachedTextWidth);
    }

    public void renderPreview(UiRenderer ui, int screenW, int screenH, float dt) {
        boolean yawEnabled = showYaw.getValue();
        String previewText = cachedTextWidth > 0.0f
                ? cachedText
                : (yawEnabled ? "NE (-135\u00B0)" : "NE");
        float width = ui.measureText(FontManager.MONO_MEDIUM, FONT_SIZE, previewText);
        drawBox(ui, screenW, screenH, previewText, width);
    }

    private void drawBox(UiRenderer ui, int screenW, int screenH, String text, float textWidth) {
        int pad = getPadding();
        int boxW = Math.max(1, Math.round(textWidth) + pad * 2);
        int boxH = Math.max(1, Math.round(TEXT_HEIGHT) + pad * 2);
        setDimensions(boxW, boxH);

        int rx = getScreenX(screenW);
        int ry = getScreenY(screenH);
        float scale = (float) getScale();

        if (Float.compare(scale, 1.0f) != 0) {
            ui.pushTransform(1.0f, scale, rx, ry);
        }

        int alpha = (int) Math.round(getBackgroundOpacity() * 255.0) & 0xFF;
        if (alpha > 0) {
            int fill = (alpha << 24) | (getBackgroundColor() & 0x00FFFFFF);
            ui.drawRoundedRect(rx, ry, boxW, boxH, CORNER_RADIUS, fill);
        }
        if (isShowBorder()) {
            ui.drawRoundedRectOutline(rx, ry, boxW, boxH, CORNER_RADIUS, 1.0f, Theme.getActive().border());
        }

        ui.drawText(
                FontManager.MONO_MEDIUM,
                FONT_SIZE,
                rx + pad,
                ry + boxH * 0.5f,
                text,
                getTextColor(),
                UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE
        );

        if (Float.compare(scale, 1.0f) != 0) {
            ui.popTransform();
        }
    }
}
