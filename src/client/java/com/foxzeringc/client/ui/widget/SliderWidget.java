package com.foxzeringc.client.ui.widget;

import com.foxzeringc.client.compat.Keys;
import com.mojang.blaze3d.platform.InputConstants;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.AnimationUtil;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;

import java.util.Locale;
import java.util.Objects;

public class SliderWidget extends FoxzeringWidget {

    private static final float BADGE_WIDTH = 54f;
    private static final float BADGE_GAP = 10f;
    private static final float TRACK_HEIGHT = 6f;
    private static final float THUMB_RADIUS = 6f;

    private final Setting.IntSetting intSetting;
    private final Setting.DoubleSetting doubleSetting;

    private boolean dragging;
    private boolean editing;
    private boolean selectAllOnType;
    private String editBuffer = "";
    private final AnimationUtil.SmoothValue visualRatio;

    public SliderWidget(float x, float y, float width, float height, Setting.IntSetting setting) {
        super(x, y, width, height, Objects.requireNonNull(setting, "IntSetting must not be null").getDescription());
        this.intSetting = setting;
        this.doubleSetting = null;
        this.visualRatio = new AnimationUtil.SmoothValue(computeNormalizedValue(), 80f);
    }

    public SliderWidget(float x, float y, float width, float height, Setting.DoubleSetting setting) {
        super(x, y, width, height, Objects.requireNonNull(setting, "DoubleSetting must not be null").getDescription());
        this.intSetting = null;
        this.doubleSetting = setting;
        this.visualRatio = new AnimationUtil.SmoothValue(computeNormalizedValue(), 80f);
    }

    @Override
    protected void onRender(UiRenderer ui, double mouseX, double mouseY, float dt) {
        Theme.ThemePreset theme = Theme.getActive();
        float hover = getHoverProgress();

        float trackX = x;
        float trackW = Math.max(24f, width - BADGE_WIDTH - BADGE_GAP);
        float trackY = y + (height - TRACK_HEIGHT) * 0.5f;
        float trackRadius = TRACK_HEIGHT * 0.5f;

        float targetRatio = computeNormalizedValue();
        if (dragging) {
            visualRatio.snap(targetRatio);
        } else {
            visualRatio.setTarget(targetRatio);
        }
        float ratio = visualRatio.update(dt);

        ui.drawRoundedRect(trackX, trackY, trackW, TRACK_HEIGHT, trackRadius, theme.surfacePressed());
        ui.drawRoundedRectOutline(trackX, trackY, trackW, TRACK_HEIGHT, trackRadius, 1f,
                AnimationUtil.lerpColor(theme.border(), theme.borderHover(), hover));

        float fillW = Math.max(0f, trackW * ratio);
        if (fillW > 1f) {
            int fillColor = AnimationUtil.lerpColor(theme.accent(), theme.accentHover(),
                    dragging ? 0.5f : hover * 0.35f);
            ui.drawRoundedRect(trackX, trackY, Math.max(TRACK_HEIGHT, fillW), TRACK_HEIGHT, trackRadius, fillColor);
        }

        float thumbCx = trackX + fillW;
        float thumbCy = y + height * 0.5f;
        int thumbColor = (dragging || isTrackHovered(mouseX, mouseY)) ? theme.accentHover() : theme.textPrimary();
        ui.drawCircle(thumbCx, thumbCy, THUMB_RADIUS, thumbColor);
        ui.drawCircleOutline(thumbCx, thumbCy, THUMB_RADIUS, 1f, theme.canvas());

        float badgeX = x + width - BADGE_WIDTH;
        float badgeH = Math.min(height, 22f);
        float badgeY = y + (height - badgeH) * 0.5f;

        ui.drawRoundedRect(badgeX, badgeY, BADGE_WIDTH, badgeH, 4f, theme.surfacePressed());
        int badgeBorder = editing ? theme.accent()
                : (isBadgeHovered(mouseX, mouseY) ? theme.borderHover() : theme.border());
        ui.drawRoundedRectOutline(badgeX, badgeY, BADGE_WIDTH, badgeH, 4f, 1f, badgeBorder);

        String displayText = editing ? editBuffer : formatCurrentValue();
        int textColor = editing ? theme.textPrimary() : theme.textSecondary();
        ui.drawText(FontManager.MONO_REGULAR, 11f, badgeX + BADGE_WIDTH * 0.5f, badgeY + badgeH * 0.5f,
                displayText, textColor, UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled) {
            return false;
        }
        if (button != Keys.MOUSE_LEFT) {
            if (editing) {
                commitEdit();
            }
            return false;
        }

        if (isBadgeHovered(mouseX, mouseY)) {
            if (!editing) {
                editing = true;
                editBuffer = formatCurrentValue();
                selectAllOnType = true;
            }
            return true;
        }

        if (editing) {
            commitEdit();
        }

        if (isTrackAreaHovered(mouseX, mouseY)) {
            dragging = true;
            updateFromMouseX(mouseX);
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == Keys.MOUSE_LEFT && dragging) {
            dragging = false;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging && button == Keys.MOUSE_LEFT) {
            updateFromMouseX(mouseX);
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!editing) {
            return false;
        }
        if (keyCode == Keys.KEY_ENTER || keyCode == Keys.KEY_KP_ENTER) {
            commitEdit();
            return true;
        }
        if (keyCode == Keys.KEY_ESCAPE) {
            cancelEdit();
            return true;
        }
        if (keyCode == Keys.KEY_BACKSPACE) {
            if (selectAllOnType) {
                editBuffer = "";
                selectAllOnType = false;
            } else if (!editBuffer.isEmpty()) {
                editBuffer = editBuffer.substring(0, editBuffer.length() - 1);
            }
            return true;
        }
        return true;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (!editing) {
            return false;
        }
        boolean valid = (codePoint >= '0' && codePoint <= '9')
                || (codePoint == '-' && isNegativeAllowed() && (selectAllOnType || editBuffer.isEmpty()))
                || (codePoint == '.' && doubleSetting != null && (selectAllOnType || !editBuffer.contains(".")));
        if (valid) {
            if (selectAllOnType) {
                editBuffer = String.valueOf(codePoint);
                selectAllOnType = false;
            } else if (editBuffer.length() < 10) {
                editBuffer += codePoint;
            }
        }
        return true;
    }

    public boolean isEditing() {
        return editing;
    }

    public void commitEdit() {
        if (!editing) {
            return;
        }
        editing = false;
        selectAllOnType = false;
        String trimmed = editBuffer.trim();
        if (trimmed.isEmpty() || "-".equals(trimmed) || ".".equals(trimmed)) {
            return;
        }
        try {
            if (intSetting != null) {
                int parsed = (int) Math.round(Double.parseDouble(trimmed));
                intSetting.setValue(parsed);
            } else if (doubleSetting != null) {
                double parsed = Double.parseDouble(trimmed);
                if (Double.isFinite(parsed)) {
                    doubleSetting.setValue(parsed);
                }
            }
        } catch (NumberFormatException ignored) {

        }
    }

    public void cancelEdit() {
        editing = false;
        selectAllOnType = false;
        editBuffer = formatCurrentValue();
    }

    private void updateFromMouseX(double mouseX) {
        float trackX = x;
        float trackW = Math.max(24f, width - BADGE_WIDTH - BADGE_GAP);
        float ratio = AnimationUtil.clamp((float) ((mouseX - trackX) / trackW), 0f, 1f);
        if (intSetting != null) {
            int min = intSetting.getMin();
            int max = intSetting.getMax();
            int val = Math.round(min + ratio * (max - min));
            intSetting.setValue(val);
        } else if (doubleSetting != null) {
            double min = doubleSetting.getMin();
            double max = doubleSetting.getMax();
            double val = min + ratio * (max - min);
            doubleSetting.setValue(val);
        }
    }

    private float computeNormalizedValue() {
        if (intSetting != null) {
            int min = intSetting.getMin();
            int max = intSetting.getMax();
            if (max == min) {
                return 0f;
            }
            return AnimationUtil.clamp((float) (intSetting.getValue() - min) / (max - min), 0f, 1f);
        } else {
            double min = doubleSetting.getMin();
            double max = doubleSetting.getMax();
            if (max == min) {
                return 0f;
            }
            return AnimationUtil.clamp((float) ((doubleSetting.getValue() - min) / (max - min)), 0f, 1f);
        }
    }

    private String formatCurrentValue() {
        if (intSetting != null) {
            return Integer.toString(intSetting.getValue());
        }
        double step = doubleSetting.getStep();
        double val = doubleSetting.getValue();
        if (step >= 1.0) {
            return String.format(Locale.ROOT, "%.0f", val);
        } else if (step >= 0.1) {
            return String.format(Locale.ROOT, "%.1f", val);
        }
        return String.format(Locale.ROOT, "%.2f", val);
    }

    private boolean isNegativeAllowed() {
        return intSetting != null ? intSetting.getMin() < 0 : doubleSetting.getMin() < 0.0;
    }

    private boolean isBadgeHovered(double mouseX, double mouseY) {
        float badgeX = x + width - BADGE_WIDTH;
        float badgeH = Math.min(height, 22f);
        float badgeY = y + (height - badgeH) * 0.5f;
        return mouseX >= badgeX && mouseX <= badgeX + BADGE_WIDTH
                && mouseY >= badgeY && mouseY <= badgeY + badgeH;
    }

    private boolean isTrackAreaHovered(double mouseX, double mouseY) {
        float trackW = Math.max(24f, width - BADGE_WIDTH - BADGE_GAP);
        return mouseX >= x - THUMB_RADIUS && mouseX <= x + trackW + THUMB_RADIUS
                && mouseY >= y && mouseY <= y + height;
    }

    private boolean isTrackHovered(double mouseX, double mouseY) {
        return isTrackAreaHovered(mouseX, mouseY);
    }
}
