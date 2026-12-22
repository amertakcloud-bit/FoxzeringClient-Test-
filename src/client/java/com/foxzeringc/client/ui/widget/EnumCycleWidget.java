package com.foxzeringc.client.ui.widget;

import com.foxzeringc.client.compat.Keys;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.AnimationUtil;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;

import java.util.Objects;

public class EnumCycleWidget<E extends Enum<E>> extends FoxzeringWidget {

    private final Setting.EnumSetting<E> setting;

    public EnumCycleWidget(float x, float y, float width, float height, Setting.EnumSetting<E> setting) {
        super(x, y, width, height, Objects.requireNonNull(setting, "EnumSetting must not be null").getDescription());
        this.setting = setting;
    }

    @Override
    protected void onRender(UiRenderer ui, double mouseX, double mouseY, float dt) {
        Theme.ThemePreset theme = Theme.getActive();
        float hover = getHoverProgress();
        float radius = height * 0.5f;

        int bgColor = AnimationUtil.lerpColor(theme.surfacePressed(), theme.surfaceElevated(), hover);
        int borderColor = AnimationUtil.lerpColor(theme.border(), theme.borderHover(), hover);

        ui.drawRoundedRect(x, y, width, height, radius, bgColor);
        ui.drawRoundedRectOutline(x, y, width, height, radius, 1f, borderColor);

        String label = formatEnumName(setting.getValue());
        int textColor = AnimationUtil.lerpColor(theme.textPrimary(), theme.accentHover(), hover * 0.35f);
        ui.drawText(FontManager.INTER_MEDIUM, 11.5f, x + width * 0.5f, y + height * 0.5f,
                label, textColor, UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        if (button == Keys.MOUSE_LEFT) {
            setting.cycle();
            return true;
        }
        if (button == Keys.MOUSE_RIGHT) {
            E[] constants = setting.getConstants();
            int prev = (setting.getValue().ordinal() - 1 + constants.length) % constants.length;
            setting.setValue(constants[prev]);
            return true;
        }
        return false;
    }

    public Setting.EnumSetting<E> getSetting() {
        return setting;
    }

    private String formatEnumName(E value) {
        String raw = value.name().replace('_', ' ').toLowerCase();
        StringBuilder sb = new StringBuilder(raw.length());
        boolean capNext = true;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == ' ') {
                sb.append(' ');
                capNext = true;
            } else if (capNext) {
                sb.append(Character.toUpperCase(c));
                capNext = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
