package com.foxzeringc.client.module.hud;

import com.foxzeringc.client.module.HudModule;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.AnimationUtil;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class KeystrokesModule extends HudModule {

    private static final int KEY_SIZE = 22;
    private static final int GAP = 2;
    private static final int GRID_WIDTH = KEY_SIZE * 3 + GAP * 2;
    private static final int SPACE_HEIGHT = 14;
    private static final float KEY_CORNER_RADIUS = 3.0f;
    private static final float LABEL_FONT_SIZE = 10.5f;
    private static final float CPS_FONT_SIZE = 8.5f;
    private static final float ANIM_DURATION_MS = 75.0f;

    private final Setting.BoolSetting showCps;
    private final Setting.BoolSetting showMouse;
    private final Setting.BoolSetting showSpace;

    private final AnimationUtil.SmoothValue wAnim = new AnimationUtil.SmoothValue(0.0f, ANIM_DURATION_MS);
    private final AnimationUtil.SmoothValue aAnim = new AnimationUtil.SmoothValue(0.0f, ANIM_DURATION_MS);
    private final AnimationUtil.SmoothValue sAnim = new AnimationUtil.SmoothValue(0.0f, ANIM_DURATION_MS);
    private final AnimationUtil.SmoothValue dAnim = new AnimationUtil.SmoothValue(0.0f, ANIM_DURATION_MS);
    private final AnimationUtil.SmoothValue lmbAnim = new AnimationUtil.SmoothValue(0.0f, ANIM_DURATION_MS);
    private final AnimationUtil.SmoothValue rmbAnim = new AnimationUtil.SmoothValue(0.0f, ANIM_DURATION_MS);
    private final AnimationUtil.SmoothValue spaceAnim = new AnimationUtil.SmoothValue(0.0f, ANIM_DURATION_MS);

    private int cachedLeftCps = -1;
    private int cachedRightCps = -1;
    private String cachedLeftCpsText = "0 CPS";
    private String cachedRightCpsText = "0 CPS";

    public KeystrokesModule() {
        super("keystrokes", "Keystrokes", "Displays WASD, Space, and mouse button presses with smooth animations.");
        setPosition(0.02, 0.20);
        this.showCps = registerSetting(Setting.bool(
                "show_cps",
                "Show CPS",
                "Display live CPS inside LMB and RMB keys",
                true
        ));
        this.showMouse = registerSetting(Setting.bool(
                "show_mouse",
                "Show Mouse Buttons",
                "Display LMB and RMB keys",
                true
        ));
        this.showSpace = registerSetting(Setting.bool(
                "show_space",
                "Show Spacebar",
                "Display the Spacebar key",
                true
        ));
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, float partialTick) {

    }

    public void renderNanoVg(UiRenderer ui, int screenW, int screenH, float dt) {
        Minecraft client = Minecraft.getInstance();
        boolean wDown = client.options.keyUp.isDown();
        boolean aDown = client.options.keyLeft.isDown();
        boolean sDown = client.options.keyDown.isDown();
        boolean dDown = client.options.keyRight.isDown();
        boolean lmbDown = client.options.keyAttack.isDown();
        boolean rmbDown = client.options.keyUse.isDown();
        boolean spaceDown = client.options.keyJump.isDown();

        wAnim.setTarget(wDown ? 1.0f : 0.0f);
        aAnim.setTarget(aDown ? 1.0f : 0.0f);
        sAnim.setTarget(sDown ? 1.0f : 0.0f);
        dAnim.setTarget(dDown ? 1.0f : 0.0f);
        lmbAnim.setTarget(lmbDown ? 1.0f : 0.0f);
        rmbAnim.setTarget(rmbDown ? 1.0f : 0.0f);
        spaceAnim.setTarget(spaceDown ? 1.0f : 0.0f);

        float wT = wAnim.update(dt);
        float aT = aAnim.update(dt);
        float sT = sAnim.update(dt);
        float dT = dAnim.update(dt);
        float lmbT = lmbAnim.update(dt);
        float rmbT = rmbAnim.update(dt);
        float spaceT = spaceAnim.update(dt);

        if (showCps.getValue() && showMouse.getValue()) {
            int left = CpsModule.getLeftCps();
            int right = CpsModule.getRightCps();
            if (left != cachedLeftCps) {
                cachedLeftCps = left;
                cachedLeftCpsText = left + " CPS";
            }
            if (right != cachedRightCps) {
                cachedRightCps = right;
                cachedRightCpsText = right + " CPS";
            }
        }

        drawGrid(ui, screenW, screenH, wT, aT, sT, dT, lmbT, rmbT, spaceT, cachedLeftCpsText, cachedRightCpsText);
    }

    public void renderPreview(UiRenderer ui, int screenW, int screenH, float dt) {
        drawGrid(ui, screenW, screenH, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, "12 CPS", "8 CPS");
    }

    private void drawGrid(
            UiRenderer ui,
            int screenW,
            int screenH,
            float wT,
            float aT,
            float sT,
            float dT,
            float lmbT,
            float rmbT,
            float spaceT,
            String leftCpsText,
            String rightCpsText
    ) {
        boolean mouseEnabled = showMouse.getValue();
        boolean spaceEnabled = showSpace.getValue();
        boolean cpsEnabled = showCps.getValue();
        int mouseHeight = cpsEnabled ? 22 : 18;

        int gridH = KEY_SIZE * 2 + GAP;
        if (mouseEnabled) {
            gridH += GAP + mouseHeight;
        }
        if (spaceEnabled) {
            gridH += GAP + SPACE_HEIGHT;
        }

        int pad = getPadding();
        int boxW = GRID_WIDTH + pad * 2;
        int boxH = gridH + pad * 2;
        setDimensions(boxW, boxH);

        int rx = getScreenX(screenW);
        int ry = getScreenY(screenH);
        float scale = (float) getScale();

        if (Float.compare(scale, 1.0f) != 0) {
            ui.pushTransform(1.0f, scale, rx, ry);
        }

        float gx = rx + pad;
        float gy = ry + pad;

        drawKey(ui, gx + KEY_SIZE + GAP, gy, KEY_SIZE, KEY_SIZE, "W", null, wT);

        float row2Y = gy + KEY_SIZE + GAP;
        drawKey(ui, gx, row2Y, KEY_SIZE, KEY_SIZE, "A", null, aT);
        drawKey(ui, gx + KEY_SIZE + GAP, row2Y, KEY_SIZE, KEY_SIZE, "S", null, sT);
        drawKey(ui, gx + (KEY_SIZE + GAP) * 2, row2Y, KEY_SIZE, KEY_SIZE, "D", null, dT);

        float nextY = row2Y + KEY_SIZE + GAP;

        if (mouseEnabled) {
            float mouseW = (GRID_WIDTH - GAP) * 0.5f;
            drawKey(ui, gx, nextY, mouseW, mouseHeight, "LMB", cpsEnabled ? leftCpsText : null, lmbT);
            drawKey(ui, gx + mouseW + GAP, nextY, mouseW, mouseHeight, "RMB", cpsEnabled ? rightCpsText : null, rmbT);
            nextY += mouseHeight + GAP;
        }

        if (spaceEnabled) {
            drawSpaceKey(ui, gx, nextY, GRID_WIDTH, SPACE_HEIGHT, spaceT);
        }

        if (Float.compare(scale, 1.0f) != 0) {
            ui.popTransform();
        }
    }

    private void drawKey(UiRenderer ui, float x, float y, float w, float h, String label, String subLabel, float pressT) {
        Theme.ThemePreset theme = Theme.getActive();
        int alpha = (int) Math.round(getBackgroundOpacity() * 255.0) & 0xFF;
        int idleFill = (Math.max(alpha, 140) << 24) | (getBackgroundColor() & 0x00FFFFFF);
        int activeFill = theme.accent();
        int fill = AnimationUtil.lerpColor(idleFill, activeFill, pressT);

        ui.drawRoundedRect(x, y, w, h, KEY_CORNER_RADIUS, fill);

        if (isShowBorder()) {
            int border = AnimationUtil.lerpColor(theme.border(), theme.accentHover(), pressT);
            ui.drawRoundedRectOutline(x, y, w, h, KEY_CORNER_RADIUS, 1.0f, border);
        }

        int textCol = AnimationUtil.lerpColor(getTextColor(), theme.canvas(), pressT);
        if (subLabel == null) {
            ui.drawText(
                    FontManager.INTER_MEDIUM,
                    LABEL_FONT_SIZE,
                    x + w * 0.5f,
                    y + h * 0.5f,
                    label,
                    textCol,
                    UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE
            );
        } else {
            ui.drawText(
                    FontManager.INTER_MEDIUM,
                    9.5f,
                    x + w * 0.5f,
                    y + h * 0.35f,
                    label,
                    textCol,
                    UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE
            );
            int subCol = AnimationUtil.lerpColor(theme.textSecondary(), theme.canvas(), pressT);
            ui.drawText(
                    FontManager.MONO_REGULAR,
                    CPS_FONT_SIZE,
                    x + w * 0.5f,
                    y + h * 0.72f,
                    subLabel,
                    subCol,
                    UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE
            );
        }
    }

    private void drawSpaceKey(UiRenderer ui, float x, float y, float w, float h, float pressT) {
        Theme.ThemePreset theme = Theme.getActive();
        int alpha = (int) Math.round(getBackgroundOpacity() * 255.0) & 0xFF;
        int idleFill = (Math.max(alpha, 140) << 24) | (getBackgroundColor() & 0x00FFFFFF);
        int fill = AnimationUtil.lerpColor(idleFill, theme.accent(), pressT);

        ui.drawRoundedRect(x, y, w, h, KEY_CORNER_RADIUS, fill);

        if (isShowBorder()) {
            int border = AnimationUtil.lerpColor(theme.border(), theme.accentHover(), pressT);
            ui.drawRoundedRectOutline(x, y, w, h, KEY_CORNER_RADIUS, 1.0f, border);
        }

        int barColor = AnimationUtil.lerpColor(getTextColor(), theme.canvas(), pressT);
        float barW = w * 0.45f;
        float barX = x + (w - barW) * 0.5f;
        float barY = y + h * 0.5f;
        ui.drawLine(barX, barY, barX + barW, barY, 1.5f, barColor);
    }
}
