package com.foxzeringc.client.ui.widget;

import com.foxzeringc.client.compat.Keys;
import com.mojang.blaze3d.platform.InputConstants;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.AnimationUtil;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.system.MemoryStack;

import java.util.Locale;
import java.util.Objects;

public class ColorPickerWidget extends FoxzeringWidget {

    public static final float COLLAPSED_HEIGHT = 24f;
    public static final float EXPANDED_HEIGHT = 172f;

    private static final float SWATCH_W = 28f;
    private static final float SWATCH_H = 18f;
    private static final float PANEL_PADDING = 8f;
    private static final float HUE_BAR_W = 14f;
    private static final float ALPHA_BAR_H = 12f;
    private static final float HEX_INPUT_H = 22f;

    private enum DragTarget {
        NONE, SV_BOX, HUE_BAR, ALPHA_BAR
    }

    private final Setting.ColorSetting setting;
    private boolean expanded;
    private DragTarget dragTarget = DragTarget.NONE;

    private int lastSyncedArgb;
    private float hue;
    private float saturation;
    private float value;
    private float alpha;

    private boolean editingHex;
    private boolean selectAllHex;
    private String hexBuffer = "";

    public ColorPickerWidget(float x, float y, float width, Setting.ColorSetting setting) {
        super(x, y, width, COLLAPSED_HEIGHT,
                Objects.requireNonNull(setting, "ColorSetting must not be null").getDescription());
        this.setting = setting;
        syncFromSetting(true);
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        if (this.expanded != expanded) {
            this.expanded = expanded;
            this.height = expanded ? EXPANDED_HEIGHT : COLLAPSED_HEIGHT;
            if (!expanded && editingHex) {
                commitHexEdit();
            }
        }
    }

    @Override
    protected void onRender(UiRenderer ui, double mouseX, double mouseY, float dt) {
        syncFromSetting(false);
        Theme.ThemePreset theme = Theme.getActive();
        float hover = getHoverProgress();

        float swatchX = x;
        float swatchY = y + (COLLAPSED_HEIGHT - SWATCH_H) * 0.5f;
        drawCheckerboardRect(ui, swatchX, swatchY, SWATCH_W, SWATCH_H, 4f, theme);
        ui.drawRoundedRect(swatchX, swatchY, SWATCH_W, SWATCH_H, 4f, setting.getValue());
        ui.drawRoundedRectOutline(swatchX, swatchY, SWATCH_W, SWATCH_H, 4f, 1f,
                AnimationUtil.lerpColor(theme.border(), theme.borderHover(), hover));

        String headerHex = formatHex(setting.getValue());
        ui.drawText(FontManager.MONO_REGULAR, 11f, swatchX + SWATCH_W + 8f, y + COLLAPSED_HEIGHT * 0.5f,
                headerHex, theme.textSecondary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        String indicator = expanded ? "-" : "+";
        ui.drawText(FontManager.MONO_MEDIUM, 12f, x + width - 6f, y + COLLAPSED_HEIGHT * 0.5f,
                indicator, theme.textSecondary(), UiRenderer.ALIGN_RIGHT | UiRenderer.ALIGN_MIDDLE);

        if (!expanded) {
            return;
        }

        float panelX = x;
        float panelY = y + COLLAPSED_HEIGHT + 4f;
        float panelW = width;
        float panelH = EXPANDED_HEIGHT - COLLAPSED_HEIGHT - 4f;

        ui.drawRoundedRect(panelX, panelY, panelW, panelH, 6f, theme.surface());
        ui.drawRoundedRectOutline(panelX, panelY, panelW, panelH, 6f, 1f, theme.border());

        float innerX = panelX + PANEL_PADDING;
        float innerY = panelY + PANEL_PADDING;
        float innerW = Math.max(40f, panelW - PANEL_PADDING * 2f);

        float svW = Math.max(24f, innerW - HUE_BAR_W - 8f);
        float svH = panelH - PANEL_PADDING * 2f - ALPHA_BAR_H - HEX_INPUT_H - 14f;
        float hueX = innerX + svW + 8f;

        drawSvBox(ui, innerX, innerY, svW, svH, theme);
        drawHueBar(ui, hueX, innerY, HUE_BAR_W, svH, theme);

        float alphaY = innerY + svH + 7f;
        drawAlphaBar(ui, innerX, alphaY, innerW, ALPHA_BAR_H, theme);

        float hexY = alphaY + ALPHA_BAR_H + 7f;
        drawHexInput(ui, innerX, hexY, innerW, HEX_INPUT_H, mouseX, mouseY, theme);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled) {
            return false;
        }
        if (button != Keys.MOUSE_LEFT) {
            if (editingHex) {
                commitHexEdit();
            }
            return false;
        }

        if (mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + COLLAPSED_HEIGHT) {
            if (editingHex) {
                commitHexEdit();
            }
            setExpanded(!expanded);
            return true;
        }

        if (!expanded) {
            return false;
        }

        float panelX = x;
        float panelY = y + COLLAPSED_HEIGHT + 4f;
        float panelW = width;
        float panelH = EXPANDED_HEIGHT - COLLAPSED_HEIGHT - 4f;
        float innerX = panelX + PANEL_PADDING;
        float innerY = panelY + PANEL_PADDING;
        float innerW = Math.max(40f, panelW - PANEL_PADDING * 2f);
        float svW = Math.max(24f, innerW - HUE_BAR_W - 8f);
        float svH = panelH - PANEL_PADDING * 2f - ALPHA_BAR_H - HEX_INPUT_H - 14f;
        float hueX = innerX + svW + 8f;
        float alphaY = innerY + svH + 7f;
        float hexY = alphaY + ALPHA_BAR_H + 7f;

        if (hit(mouseX, mouseY, innerX, hexY, innerW, HEX_INPUT_H)) {
            if (!editingHex) {
                editingHex = true;
                hexBuffer = formatHex(setting.getValue());
                selectAllHex = true;
            }
            return true;
        }

        if (editingHex) {
            commitHexEdit();
        }

        if (hit(mouseX, mouseY, innerX, innerY, svW, svH)) {
            dragTarget = DragTarget.SV_BOX;
            updateSvFromMouse(mouseX, mouseY, innerX, innerY, svW, svH);
            return true;
        }
        if (hit(mouseX, mouseY, hueX, innerY, HUE_BAR_W, svH)) {
            dragTarget = DragTarget.HUE_BAR;
            updateHueFromMouse(mouseY, innerY, svH);
            return true;
        }
        if (hit(mouseX, mouseY, innerX, alphaY, innerW, ALPHA_BAR_H)) {
            dragTarget = DragTarget.ALPHA_BAR;
            updateAlphaFromMouse(mouseX, innerX, innerW);
            return true;
        }

        return isMouseOver(mouseX, mouseY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == Keys.MOUSE_LEFT && dragTarget != DragTarget.NONE) {
            dragTarget = DragTarget.NONE;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (!expanded || button != Keys.MOUSE_LEFT || dragTarget == DragTarget.NONE) {
            return false;
        }
        float panelX = x;
        float panelY = y + COLLAPSED_HEIGHT + 4f;
        float panelW = width;
        float panelH = EXPANDED_HEIGHT - COLLAPSED_HEIGHT - 4f;
        float innerX = panelX + PANEL_PADDING;
        float innerY = panelY + PANEL_PADDING;
        float innerW = Math.max(40f, panelW - PANEL_PADDING * 2f);
        float svW = Math.max(24f, innerW - HUE_BAR_W - 8f);
        float svH = panelH - PANEL_PADDING * 2f - ALPHA_BAR_H - HEX_INPUT_H - 14f;

        switch (dragTarget) {
            case SV_BOX -> updateSvFromMouse(mouseX, mouseY, innerX, innerY, svW, svH);
            case HUE_BAR -> updateHueFromMouse(mouseY, innerY, svH);
            case ALPHA_BAR -> updateAlphaFromMouse(mouseX, innerX, innerW);
            case NONE -> { }
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!editingHex) {
            return false;
        }
        if (keyCode == Keys.KEY_ENTER || keyCode == Keys.KEY_KP_ENTER) {
            commitHexEdit();
            return true;
        }
        if (keyCode == Keys.KEY_ESCAPE) {
            editingHex = false;
            selectAllHex = false;
            return true;
        }
        if (keyCode == Keys.KEY_BACKSPACE) {
            if (selectAllHex) {
                hexBuffer = "#";
                selectAllHex = false;
            } else if (hexBuffer.length() > 1) {
                hexBuffer = hexBuffer.substring(0, hexBuffer.length() - 1);
            } else {
                hexBuffer = "#";
            }
            return true;
        }
        return true;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (!editingHex) {
            return false;
        }
        char upper = Character.toUpperCase(codePoint);
        boolean isHexChar = (upper >= '0' && upper <= '9') || (upper >= 'A' && upper <= 'F');
        if (isHexChar) {
            if (selectAllHex) {
                hexBuffer = "#" + upper;
                selectAllHex = false;
            } else if (hexBuffer.length() < 9) {
                hexBuffer += upper;
            }
        }
        return true;
    }

    public boolean isEditingHex() {
        return editingHex;
    }

    public void commitHexEdit() {
        if (!editingHex) {
            return;
        }
        editingHex = false;
        selectAllHex = false;
        String raw = hexBuffer.startsWith("#") ? hexBuffer.substring(1) : hexBuffer;
        try {
            if (raw.length() == 6) {
                int rgb = Integer.parseUnsignedInt(raw, 16);
                int a = (setting.getValue() >>> 24) & 0xFF;
                setting.setValue((a << 24) | (rgb & 0x00FFFFFF));
                syncFromSetting(true);
            } else if (raw.length() == 8) {
                int argb = (int) Long.parseLong(raw, 16);
                setting.setValue(argb);
                syncFromSetting(true);
            }
        } catch (NumberFormatException ignored) {

        }
    }

    private void drawSvBox(UiRenderer ui, float bx, float by, float bw, float bh, Theme.ThemePreset theme) {
        long vg = ui.getVg();
        int pureHue = hsvToArgb(hue, 1f, 1f, 1f);

        try (MemoryStack stack = MemoryStack.stackPush()) {
            NVGColor white = fillNvgColor(NVGColor.malloc(stack), 0xFFFFFFFF);
            NVGColor hueCol = fillNvgColor(NVGColor.malloc(stack), pureHue);
            NVGColor transparent = fillNvgColor(NVGColor.malloc(stack), 0x00000000);
            NVGColor black = fillNvgColor(NVGColor.malloc(stack), 0xFF000000);

            NVGPaint horiz = NVGPaint.malloc(stack);
            NanoVG.nvgLinearGradient(vg, bx, by, bx + bw, by, white, hueCol, horiz);
            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgRoundedRect(vg, bx, by, bw, bh, 4f);
            NanoVG.nvgFillPaint(vg, horiz);
            NanoVG.nvgFill(vg);

            NVGPaint vert = NVGPaint.malloc(stack);
            NanoVG.nvgLinearGradient(vg, bx, by, bx, by + bh, transparent, black, vert);
            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgRoundedRect(vg, bx, by, bw, bh, 4f);
            NanoVG.nvgFillPaint(vg, vert);
            NanoVG.nvgFill(vg);
        }

        ui.drawRoundedRectOutline(bx, by, bw, bh, 4f, 1f, theme.border());

        float cx = bx + saturation * bw;
        float cy = by + (1f - value) * bh;
        ui.drawCircleOutline(cx, cy, 4.5f, 1.5f, 0xFFFFFFFF);
        ui.drawCircleOutline(cx, cy, 5.5f, 1f, 0xFF000000);
    }

    private void drawHueBar(UiRenderer ui, float hx, float hy, float hw, float hh, Theme.ThemePreset theme) {
        long vg = ui.getVg();
        int[] stops = {0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000};
        float segH = hh / 6f;

        try (MemoryStack stack = MemoryStack.stackPush()) {
            NVGColor c1 = NVGColor.malloc(stack);
            NVGColor c2 = NVGColor.malloc(stack);
            NVGPaint paint = NVGPaint.malloc(stack);
            for (int i = 0; i < 6; i++) {
                float y0 = hy + i * segH;
                float y1 = y0 + segH;
                fillNvgColor(c1, stops[i]);
                fillNvgColor(c2, stops[i + 1]);
                NanoVG.nvgLinearGradient(vg, hx, y0, hx, y1, c1, c2, paint);
                NanoVG.nvgBeginPath(vg);
                NanoVG.nvgRect(vg, hx, y0, hw, segH + 0.5f);
                NanoVG.nvgFillPaint(vg, paint);
                NanoVG.nvgFill(vg);
            }
        }

        ui.drawRoundedRectOutline(hx, hy, hw, hh, 3f, 1f, theme.border());

        float iy = hy + (hue / 360f) * hh;
        ui.drawRoundedRect(hx - 1f, iy - 2f, hw + 2f, 4f, 1.5f, 0xFFFFFFFF);
        ui.drawRoundedRectOutline(hx - 1f, iy - 2f, hw + 2f, 4f, 1.5f, 1f, 0xFF000000);
    }

    private void drawAlphaBar(UiRenderer ui, float ax, float ay, float aw, float ah, Theme.ThemePreset theme) {
        drawCheckerboardRect(ui, ax, ay, aw, ah, 3f, theme);

        long vg = ui.getVg();
        int rgb = hsvToArgb(hue, saturation, value, 0f) & 0x00FFFFFF;
        int transparent = rgb;
        int opaque = 0xFF000000 | rgb;

        try (MemoryStack stack = MemoryStack.stackPush()) {
            NVGColor c0 = fillNvgColor(NVGColor.malloc(stack), transparent);
            NVGColor c1 = fillNvgColor(NVGColor.malloc(stack), opaque);
            NVGPaint paint = NVGPaint.malloc(stack);
            NanoVG.nvgLinearGradient(vg, ax, ay, ax + aw, ay, c0, c1, paint);
            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgRoundedRect(vg, ax, ay, aw, ah, 3f);
            NanoVG.nvgFillPaint(vg, paint);
            NanoVG.nvgFill(vg);
        }

        ui.drawRoundedRectOutline(ax, ay, aw, ah, 3f, 1f, theme.border());

        float ix = ax + alpha * aw;
        ui.drawRoundedRect(ix - 2f, ay - 1f, 4f, ah + 2f, 1.5f, 0xFFFFFFFF);
        ui.drawRoundedRectOutline(ix - 2f, ay - 1f, 4f, ah + 2f, 1.5f, 1f, 0xFF000000);
    }

    private void drawHexInput(UiRenderer ui, float ix, float iy, float iw, float ih,
                              double mouseX, double mouseY, Theme.ThemePreset theme) {
        boolean inputHovered = hit(mouseX, mouseY, ix, iy, iw, ih);
        ui.drawRoundedRect(ix, iy, iw, ih, 4f, theme.surfacePressed());
        int border = editingHex ? theme.accent() : (inputHovered ? theme.borderHover() : theme.border());
        ui.drawRoundedRectOutline(ix, iy, iw, ih, 4f, 1f, border);

        String text = editingHex ? hexBuffer : formatHex(setting.getValue());
        int color = editingHex ? theme.textPrimary() : theme.textSecondary();
        ui.drawText(FontManager.MONO_REGULAR, 11f, ix + 8f, iy + ih * 0.5f,
                text, color, UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
    }

    private static void drawCheckerboardRect(UiRenderer ui, float rx, float ry, float rw, float rh,
                                             float radius, Theme.ThemePreset theme) {
        ui.drawRoundedRect(rx, ry, rw, rh, radius, theme.surfacePressed());
        ui.drawRect(rx + rw * 0.5f, ry + 1f, rw * 0.5f - 1f, rh * 0.5f - 1f, theme.surfaceElevated());
        ui.drawRect(rx + 1f, ry + rh * 0.5f, rw * 0.5f - 1f, rh * 0.5f - 1f, theme.surfaceElevated());
    }

    private void updateSvFromMouse(double mouseX, double mouseY, float bx, float by, float bw, float bh) {
        saturation = AnimationUtil.clamp((float) ((mouseX - bx) / bw), 0f, 1f);
        value = 1f - AnimationUtil.clamp((float) ((mouseY - by) / bh), 0f, 1f);
        pushHsvToSetting();
    }

    private void updateHueFromMouse(double mouseY, float hy, float hh) {
        hue = AnimationUtil.clamp((float) ((mouseY - hy) / hh), 0f, 1f) * 360f;
        pushHsvToSetting();
    }

    private void updateAlphaFromMouse(double mouseX, float ax, float aw) {
        alpha = AnimationUtil.clamp((float) ((mouseX - ax) / aw), 0f, 1f);
        pushHsvToSetting();
    }

    private void pushHsvToSetting() {
        int argb = hsvToArgb(hue, saturation, value, alpha);
        lastSyncedArgb = argb;
        setting.setValue(argb);
    }

    private void syncFromSetting(boolean force) {
        int argb = setting.getValue();
        if (!force && argb == lastSyncedArgb) {
            return;
        }
        lastSyncedArgb = argb;
        alpha = ((argb >>> 24) & 0xFF) / 255f;
        float r = ((argb >>> 16) & 0xFF) / 255f;
        float g = ((argb >>> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;

        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;

        value = max;
        saturation = max == 0f ? 0f : delta / max;
        if (delta > 1e-5f) {
            if (max == r) {
                hue = 60f * (((g - b) / delta) % 6f);
            } else if (max == g) {
                hue = 60f * (((b - r) / delta) + 2f);
            } else {
                hue = 60f * (((r - g) / delta) + 4f);
            }
            if (hue < 0f) {
                hue += 360f;
            }
        }
    }

    private static int hsvToArgb(float h, float s, float v, float a) {
        float hh = ((h % 360f) + 360f) % 360f / 60f;
        int i = (int) Math.floor(hh) % 6;
        float f = hh - (int) Math.floor(hh);
        float p = v * (1f - s);
        float q = v * (1f - f * s);
        float t = v * (1f - (1f - f) * s);

        float r, g, b;
        switch (i) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }

        int ai = Math.round(AnimationUtil.clamp(a, 0f, 1f) * 255f);
        int ri = Math.round(AnimationUtil.clamp(r, 0f, 1f) * 255f);
        int gi = Math.round(AnimationUtil.clamp(g, 0f, 1f) * 255f);
        int bi = Math.round(AnimationUtil.clamp(b, 0f, 1f) * 255f);
        return (ai << 24) | (ri << 16) | (gi << 8) | bi;
    }

    private static NVGColor fillNvgColor(NVGColor out, int argb) {
        out.r(((argb >>> 16) & 0xFF) / 255f);
        out.g(((argb >>> 8) & 0xFF) / 255f);
        out.b((argb & 0xFF) / 255f);
        out.a(((argb >>> 24) & 0xFF) / 255f);
        return out;
    }

    private static String formatHex(int argb) {
        return String.format(Locale.ROOT, "#%08X", argb);
    }

    private static boolean hit(double mx, double my, float rx, float ry, float rw, float rh) {
        return mx >= rx && mx <= rx + rw && my >= ry && my <= ry + rh;
    }
}
