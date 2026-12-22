package com.foxzeringc.client.module.hud;

import com.foxzeringc.client.module.HudModule;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

public final class PingModule extends HudModule {

    private static final float FONT_SIZE = 12.0f;
    private static final float TEXT_HEIGHT = 12.0f;
    private static final float CORNER_RADIUS = 4.0f;
    private static final float UPDATE_INTERVAL_SEC = 0.5f;

    private float updateTimer = UPDATE_INTERVAL_SEC;
    private int cachedLatency = Integer.MIN_VALUE;
    private boolean cachedLocal = false;
    private String cachedText = "Local";
    private float cachedTextWidth = -1.0f;

    public PingModule() {
        super("ping", "Ping", "Displays live server latency in milliseconds.");
        setPosition(0.02, 0.12);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, float partialTick) {

    }

    public void renderNanoVg(UiRenderer ui, int screenW, int screenH, float dt) {
        updateTimer += dt;
        if (updateTimer >= UPDATE_INTERVAL_SEC || cachedTextWidth < 0.0f) {
            updateTimer = 0.0f;
            Minecraft client = Minecraft.getInstance();
            boolean local = client.isLocalServer();
            int latency = -1;

            if (!local && client.player != null) {
                ClientPacketListener connection = client.getConnection();
                if (connection != null) {
                    PlayerInfo info = connection.getPlayerInfo(client.player.getUUID());
                    if (info != null) {
                        latency = Math.max(0, info.getLatency());
                    }
                }
            }

            if (local != cachedLocal || latency != cachedLatency || cachedTextWidth < 0.0f) {
                cachedLocal = local;
                cachedLatency = latency;
                if (local) {
                    cachedText = "Local";
                } else if (latency >= 0) {
                    cachedText = latency + " ms";
                } else {
                    cachedText = "-- ms";
                }
                cachedTextWidth = ui.measureText(FontManager.MONO_MEDIUM, FONT_SIZE, cachedText);
            }
        }

        drawBox(ui, screenW, screenH, cachedText, cachedTextWidth);
    }

    public void renderPreview(UiRenderer ui, int screenW, int screenH, float dt) {
        String previewText = Minecraft.getInstance().player != null && cachedTextWidth > 0.0f
                ? cachedText
                : "24 ms";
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
