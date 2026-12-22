package com.foxzeringc.client.ui.widget;

import com.foxzeringc.client.compat.Keys;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.AnimationUtil;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class ToggleWidget extends FoxzeringWidget {

    public static final float DEFAULT_WIDTH = 34f;
    public static final float DEFAULT_HEIGHT = 18f;

    private final BooleanSupplier getter;
    private final Consumer<Boolean> setter;
    private final AnimationUtil.SmoothValue slideProgress;

    public ToggleWidget(float x, float y, Setting.BoolSetting setting) {
        this(x, y, setting::getValue, setting::setValue, setting.getDescription());
    }

    public ToggleWidget(float x, float y, BooleanSupplier getter, Consumer<Boolean> setter) {
        this(x, y, getter, setter, null);
    }

    public ToggleWidget(float x, float y, BooleanSupplier getter, Consumer<Boolean> setter, String tooltip) {
        super(x, y, DEFAULT_WIDTH, DEFAULT_HEIGHT, tooltip);
        this.getter = Objects.requireNonNull(getter, "Toggle getter must not be null");
        this.setter = Objects.requireNonNull(setter, "Toggle setter must not be null");
        this.slideProgress = new AnimationUtil.SmoothValue(getter.getAsBoolean() ? 1f : 0f, 160f);
    }

    @Override
    protected void onRender(UiRenderer ui, double mouseX, double mouseY, float dt) {
        Theme.ThemePreset theme = Theme.getActive();
        boolean active = getter.getAsBoolean();
        slideProgress.setTarget(active ? 1f : 0f);
        float t = slideProgress.update(dt);
        float hover = getHoverProgress();

        float radius = height * 0.5f;

        int inactiveBg = AnimationUtil.lerpColor(theme.surfacePressed(), theme.surfaceElevated(), hover * 0.4f);
        int activeBg = AnimationUtil.lerpColor(theme.accent(), theme.accentHover(), hover * 0.6f);
        int trackColor = AnimationUtil.lerpColor(inactiveBg, activeBg, t);

        ui.drawRoundedRect(x, y, width, height, radius, trackColor);

        if (t < 0.99f) {
            int baseBorder = AnimationUtil.lerpColor(theme.border(), theme.borderHover(), hover);
            int borderAlpha = Math.round(((baseBorder >>> 24) & 0xFF) * (1f - t));
            int borderColor = (borderAlpha << 24) | (baseBorder & 0x00FFFFFF);
            ui.drawRoundedRectOutline(x, y, width, height, radius, 1f, borderColor);
        }

        float thumbRadius = (height - 6f) * 0.5f;
        float minCx = x + radius;
        float maxCx = x + width - radius;
        float thumbCx = AnimationUtil.lerp(minCx, maxCx, t);
        float thumbCy = y + radius;

        int thumbColor = AnimationUtil.lerpColor(theme.textSecondary(), theme.canvas(), t);
        if (!active && hover > 0f) {
            thumbColor = AnimationUtil.lerpColor(thumbColor, theme.textPrimary(), hover * 0.5f);
        }
        ui.drawCircle(thumbCx, thumbCy, thumbRadius, thumbColor);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || button != Keys.MOUSE_LEFT || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        setter.accept(!getter.getAsBoolean());
        return true;
    }

    public boolean getValue() {
        return getter.getAsBoolean();
    }

    public void setValue(boolean value) {
        setter.accept(value);
    }
}
