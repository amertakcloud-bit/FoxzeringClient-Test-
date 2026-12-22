package com.foxzeringc.client.module.hud;

import com.foxzeringc.client.module.HudModule;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class FpsModule extends HudModule {

    private static final float FONT_SIZE = 12.0f;
    private static final float TEXT_HEIGHT = 12.0f;
    private static final float CORNER_RADIUS = 4.0f;
    private static final int SAMPLE_COUNT = 120;
    private static final float UPDATE_INTERVAL_SEC = 0.25f;

    private final Setting.BoolSetting showOnePercentLow;

    private final float[] frameTimes = new float[SAMPLE_COUNT];
    private int frameIndex = 0;
    private int validSamples = 0;
    private float updateTimer = UPDATE_INTERVAL_SEC;

    private int cachedFps = -1;
    private int cachedOnePercentLow = -1;
    private boolean cachedShowLow = false;
    private String cachedText = "0 FPS";
    private float cachedTextWidth = -1.0f;

    public FpsModule() {
        super("fps", "FPS", "Displays smoothed frames per second and optional 1% low FPS.");
        setPosition(0.02, 0.02);
        this.showOnePercentLow = registerSetting(Setting.bool(
                "show_one_percent_low",
                "Show 1% Low",
                "Display 1% low FPS alongside average FPS",
                false
        ));
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, float partialTick) {

    }

    public void renderNanoVg(UiRenderer ui, int screenW, int screenH, float dt) {
        if (dt > 0.0001f && dt < 1.0f) {
            frameTimes[frameIndex] = dt;
            frameIndex = (frameIndex + 1) % SAMPLE_COUNT;
            if (validSamples < SAMPLE_COUNT) {
                validSamples++;
            }
        }

        updateTimer += dt;
        boolean showLow = showOnePercentLow.getValue();
        if (updateTimer >= UPDATE_INTERVAL_SEC || showLow != cachedShowLow || cachedTextWidth < 0.0f) {
            updateTimer = 0.0f;
            int fps = Minecraft.getInstance().getFps();
            int low = showLow ? computeOnePercentLow() : 0;

            if (fps != cachedFps || low != cachedOnePercentLow || showLow != cachedShowLow || cachedTextWidth < 0.0f) {
                cachedFps = fps;
                cachedOnePercentLow = low;
                cachedShowLow = showLow;
                cachedText = showLow
                        ? fps + " FPS | 1% " + low
                        : fps + " FPS";
                cachedTextWidth = ui.measureText(FontManager.MONO_MEDIUM, FONT_SIZE, cachedText);
            }
        }

        drawBox(ui, screenW, screenH, cachedText, cachedTextWidth);
    }

    public void renderPreview(UiRenderer ui, int screenW, int screenH, float dt) {
        boolean showLow = showOnePercentLow.getValue();
        String previewText = cachedFps > 0 ? cachedText : (showLow ? "144 FPS | 1% 112" : "144 FPS");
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

    private int computeOnePercentLow() {
        if (validSamples == 0) {
            return 0;
        }

        float max1 = 0.0f;
        float max2 = 0.0f;
        for (int i = 0; i < validSamples; i++) {
            float t = frameTimes[i];
            if (t > max1) {
                max2 = max1;
                max1 = t;
            } else if (t > max2) {
                max2 = t;
            }
        }
        float targetDt = validSamples >= 10 && max2 > 0.0f ? max2 : max1;
        return targetDt > 0.0001f ? Math.round(1.0f / targetDt) : 0;
    }
}
