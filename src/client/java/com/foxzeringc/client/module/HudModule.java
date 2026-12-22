package com.foxzeringc.client.module;

import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public abstract class HudModule extends Module {

    public static final double MIN_SCALE = 0.5;
    public static final double MAX_SCALE = 2.5;

    private double x = 0.02;
    private double y = 0.02;
    private double scale = 1.0;
    private int textColor = Theme.OBSIDIAN.textPrimary();
    private int backgroundColor = Theme.OBSIDIAN.surface();
    private double backgroundOpacity = 0.75;
    private boolean showBorder = true;
    private int padding = 4;

    private int width = 60;
    private int height = 16;

    private final Setting.DoubleSetting scaleSetting;
    private final Setting.ColorSetting textColorSetting;
    private final Setting.ColorSetting backgroundColorSetting;
    private final Setting.DoubleSetting backgroundOpacitySetting;
    private final Setting.BoolSetting showBorderSetting;
    private final Setting.IntSetting paddingSetting;

    protected HudModule(String id, String name, String description) {
        super(id, name, description, Category.HUD);

        this.scaleSetting = registerSetting(Setting.ofDouble("scale", "Scale", "HUD element scale", 1.0, MIN_SCALE, MAX_SCALE, 0.05));
        this.scaleSetting.onChange(v -> this.scale = v);

        this.textColorSetting = registerSetting(Setting.color("text_color", "Text Color", "Foreground text color", this.textColor));
        this.textColorSetting.onChange(v -> this.textColor = v);

        this.backgroundColorSetting = registerSetting(Setting.color("background_color", "Background Color", "HUD box fill color", this.backgroundColor));
        this.backgroundColorSetting.onChange(v -> this.backgroundColor = v);

        this.backgroundOpacitySetting = registerSetting(Setting.ofDouble("background_opacity", "Background Opacity", "HUD box opacity", this.backgroundOpacity, 0.0, 1.0, 0.05));
        this.backgroundOpacitySetting.onChange(v -> this.backgroundOpacity = v);

        this.showBorderSetting = registerSetting(Setting.bool("show_border", "Show Border", "Draw 1px flat border around HUD box", this.showBorder));
        this.showBorderSetting.onChange(v -> this.showBorder = v);

        this.paddingSetting = registerSetting(Setting.ofInt("padding", "Padding", "Inner padding in pixels", this.padding, 0, 16, 1));
        this.paddingSetting.onChange(v -> this.padding = v);
    }

    public double getX() {
        return x;
    }

    public void setX(double x) {
        this.x = clamp01(x);
    }

    public double getY() {
        return y;
    }

    public void setY(double y) {
        this.y = clamp01(y);
    }

    public void setPosition(double x, double y) {
        this.x = clamp01(x);
        this.y = clamp01(y);
    }

    public double getScale() {
        return scale;
    }

    public void setScale(double scale) {
        this.scaleSetting.setValue(scale);
    }

    public int getTextColor() {
        return textColor;
    }

    public void setTextColor(int textColor) {
        this.textColorSetting.setValue(textColor);
    }

    public int getBackgroundColor() {
        return backgroundColor;
    }

    public void setBackgroundColor(int backgroundColor) {
        this.backgroundColorSetting.setValue(backgroundColor);
    }

    public double getBackgroundOpacity() {
        return backgroundOpacity;
    }

    public void setBackgroundOpacity(double backgroundOpacity) {
        this.backgroundOpacitySetting.setValue(backgroundOpacity);
    }

    public boolean isShowBorder() {
        return showBorder;
    }

    public void setShowBorder(boolean showBorder) {
        this.showBorderSetting.setValue(showBorder);
    }

    public int getPadding() {
        return padding;
    }

    public void setPadding(int padding) {
        this.paddingSetting.setValue(padding);
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public void setDimensions(int width, int height) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
    }

    public int getScaledWidth() {
        return Math.max(1, (int) Math.round(width * scale));
    }

    public int getScaledHeight() {
        return Math.max(1, (int) Math.round(height * scale));
    }

    public int getScreenX(int screenWidth) {
        int maxX = Math.max(0, screenWidth - getScaledWidth());
        return (int) Math.round(x * maxX);
    }

    public int getScreenY(int screenHeight) {
        int maxY = Math.max(0, screenHeight - getScaledHeight());
        return (int) Math.round(y * maxY);
    }

    public void render(GuiGraphicsExtractor graphics, float partialTick) {
    }

    protected void renderBackground(GuiGraphicsExtractor graphics, int rx, int ry, int rw, int rh) {
        int alpha = (int) Math.round(backgroundOpacity * 255.0) & 0xFF;
        if (alpha > 0) {
            int fill = (alpha << 24) | (backgroundColor & 0x00FFFFFF);
            graphics.fill(rx, ry, rx + rw, ry + rh, fill);
        }
        if (showBorder) {
            int borderColor = Theme.getActive().border();
            graphics.fill(rx, ry, rx + rw, ry + 1, borderColor);
            graphics.fill(rx, ry + rh - 1, rx + rw, ry + rh, borderColor);
            graphics.fill(rx, ry + 1, rx + 1, ry + rh - 1, borderColor);
            graphics.fill(rx + rw - 1, ry + 1, rx + rw, ry + rh - 1, borderColor);
        }
    }

    private static double clamp01(double value) {
        if (value < 0.0) {
            return 0.0;
        }
        return Math.min(1.0, value);
    }
}
