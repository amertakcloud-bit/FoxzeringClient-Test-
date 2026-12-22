package com.foxzeringc.client.module.hud;

import com.foxzeringc.client.module.HudModule;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class CpsModule extends HudModule {

    private static final int BUFFER_SIZE = 256;
    private static final int BUFFER_MASK = BUFFER_SIZE - 1;
    private static final long ONE_SECOND_NS = 1_000_000_000L;

    private static final long[] LEFT_CLICKS = new long[BUFFER_SIZE];
    private static final long[] RIGHT_CLICKS = new long[BUFFER_SIZE];
    private static int leftHead = 0;
    private static int rightHead = 0;

    private static final float FONT_SIZE = 12.0f;
    private static final float TEXT_HEIGHT = 12.0f;
    private static final float CORNER_RADIUS = 4.0f;

    private final Setting.BoolSetting showRightClick;

    private int cachedLeft = -1;
    private int cachedRight = -1;
    private boolean cachedShowRmb = true;
    private String cachedText = "CPS: 0 | 0";
    private float cachedTextWidth = -1.0f;

    public CpsModule() {
        super("cps", "CPS", "Displays left and right mouse clicks per second.");
        setPosition(0.02, 0.07);
        this.showRightClick = registerSetting(Setting.bool(
                "show_rmb",
                "Show RMB",
                "Display right-click CPS alongside left-click CPS",
                true
        ));
    }

    public static void recordLeftClick() {
        LEFT_CLICKS[leftHead] = System.nanoTime();
        leftHead = (leftHead + 1) & BUFFER_MASK;
    }

    public static void recordRightClick() {
        RIGHT_CLICKS[rightHead] = System.nanoTime();
        rightHead = (rightHead + 1) & BUFFER_MASK;
    }

    public static int getLeftCps() {
        return countRecent(LEFT_CLICKS);
    }

    public static int getRightCps() {
        return countRecent(RIGHT_CLICKS);
    }

    private static int countRecent(long[] buffer) {
        long now = System.nanoTime();
        int count = 0;
        for (int i = 0; i < BUFFER_SIZE; i++) {
            long ts = buffer[i];
            if (ts != 0L && (now - ts) <= ONE_SECOND_NS) {
                count++;
            }
        }
        return count;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, float partialTick) {

    }

    public void renderNanoVg(UiRenderer ui, int screenW, int screenH, float dt) {
        int left = getLeftCps();
        int right = getRightCps();
        boolean showRmb = showRightClick.getValue();

        if (left != cachedLeft || right != cachedRight || showRmb != cachedShowRmb || cachedTextWidth < 0.0f) {
            cachedLeft = left;
            cachedRight = right;
            cachedShowRmb = showRmb;
            cachedText = showRmb
                    ? "CPS: " + left + " | " + right
                    : "CPS: " + left;
            cachedTextWidth = ui.measureText(FontManager.MONO_MEDIUM, FONT_SIZE, cachedText);
        }

        drawBox(ui, screenW, screenH, cachedText, cachedTextWidth);
    }

    public void renderPreview(UiRenderer ui, int screenW, int screenH, float dt) {
        boolean showRmb = showRightClick.getValue();
        String previewText = showRmb ? "CPS: 12 | 8" : "CPS: 12";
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
