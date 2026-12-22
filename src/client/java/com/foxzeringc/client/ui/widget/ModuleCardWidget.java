package com.foxzeringc.client.ui.widget;

import com.foxzeringc.client.compat.Keys;
import com.foxzeringc.client.module.Module;
import com.foxzeringc.client.ui.render.AnimationUtil;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import org.lwjgl.nanovg.NanoVG;

import java.util.Objects;
import java.util.function.Consumer;

public class ModuleCardWidget extends FoxzeringWidget {

    public static final float CARD_RADIUS = 6f;
    public static final float PADDING = 12f;
    private static final float GEAR_BUTTON_SIZE = 20f;

    private final Module module;
    private final Consumer<Module> onOpenSettings;
    private final ToggleWidget toggleWidget;
    private final AnimationUtil.SmoothValue gearHover = new AnimationUtil.SmoothValue(0f, 120f);

    public ModuleCardWidget(float x, float y, float width, float height, Module module, Consumer<Module> onOpenSettings) {
        super(x, y, width, height, Objects.requireNonNull(module, "Module must not be null").getDescription());
        this.module = module;
        this.onOpenSettings = onOpenSettings;
        this.toggleWidget = new ToggleWidget(0f, 0f, module::isEnabled, module::setEnabled);
        layoutChildren();
    }

    public ModuleCardWidget(float x, float y, float width, float height, Module module) {
        this(x, y, width, height, module, null);
    }

    @Override
    public void setPosition(float x, float y) {
        super.setPosition(x, y);
        layoutChildren();
    }

    @Override
    public void setSize(float width, float height) {
        super.setSize(width, height);
        layoutChildren();
    }

    @Override
    public void setBounds(float x, float y, float width, float height) {
        super.setBounds(x, y, width, height);
        layoutChildren();
    }

    private void layoutChildren() {
        toggleWidget.setPosition(
                x + width - PADDING - ToggleWidget.DEFAULT_WIDTH,
                y + PADDING
        );
    }

    @Override
    protected void onRender(UiRenderer ui, double mouseX, double mouseY, float dt) {
        Theme.ThemePreset theme = Theme.getActive();
        float hover = getHoverProgress();

        int bgColor = AnimationUtil.lerpColor(theme.surface(), theme.surfaceElevated(), hover);
        int baseBorder = module.isEnabled()
                ? AnimationUtil.lerpColor(theme.border(), theme.accent(), 0.35f)
                : theme.border();
        int borderColor = AnimationUtil.lerpColor(baseBorder, theme.borderHover(), hover);

        ui.drawRoundedRect(x, y, width, height, CARD_RADIUS, bgColor);
        ui.drawRoundedRectOutline(x, y, width, height, CARD_RADIUS, 1f, borderColor);

        float textX = x + PADDING;
        float titleY = y + PADDING + 9f;
        float maxTitleW = Math.max(20f, width - PADDING * 2f - ToggleWidget.DEFAULT_WIDTH - 8f);
        String title = truncateText(ui, FontManager.INTER_MEDIUM, 13f, module.getName(), maxTitleW);
        ui.drawText(FontManager.INTER_MEDIUM, 13f, textX, titleY,
                title, theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        toggleWidget.render(ui, mouseX, mouseY, dt);

        boolean hasSettings = !module.getSettings().isEmpty();
        float descMaxW = Math.max(20f, width - PADDING * 2f - (hasSettings ? GEAR_BUTTON_SIZE + 8f : 0f));
        String desc = truncateText(ui, FontManager.INTER_REGULAR, 11f, module.getDescription(), descMaxW);
        float descY = y + height - PADDING - 7f;
        ui.drawText(FontManager.INTER_REGULAR, 11f, textX, descY,
                desc, theme.textSecondary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        if (hasSettings) {
            float gearCx = x + width - PADDING - GEAR_BUTTON_SIZE * 0.5f;
            float gearCy = y + height - PADDING - GEAR_BUTTON_SIZE * 0.5f;
            boolean gearHovered = isGearHovered(mouseX, mouseY);
            gearHover.setTarget(gearHovered ? 1f : 0f);
            float gh = gearHover.update(dt);

            if (gh > 0.01f) {
                int pillBg = AnimationUtil.lerpColor(theme.surface(), theme.surfacePressed(), gh);
                ui.drawRoundedRect(gearCx - 10f, gearCy - 10f, GEAR_BUTTON_SIZE, GEAR_BUTTON_SIZE, 4f, pillBg);
            }

            int gearColor = AnimationUtil.lerpColor(theme.textSecondary(), theme.accent(), gh);
            drawGearIcon(ui, gearCx, gearCy, 6.5f, gearColor);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || button != Keys.MOUSE_LEFT || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        if (toggleWidget.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (!module.getSettings().isEmpty() && isGearHovered(mouseX, mouseY)) {
            if (onOpenSettings != null) {
                onOpenSettings.accept(module);
            }
            return true;
        }
        module.toggle();
        return true;
    }

    public Module getModule() {
        return module;
    }

    public ToggleWidget getToggleWidget() {
        return toggleWidget;
    }

    private boolean isGearHovered(double mouseX, double mouseY) {
        float gx = x + width - PADDING - GEAR_BUTTON_SIZE;
        float gy = y + height - PADDING - GEAR_BUTTON_SIZE;
        return mouseX >= gx && mouseX <= gx + GEAR_BUTTON_SIZE
                && mouseY >= gy && mouseY <= gy + GEAR_BUTTON_SIZE;
    }

    private static void drawGearIcon(UiRenderer ui, float cx, float cy, float outerRadius, int argb) {
        long vg = ui.getVg();
        int teeth = 8;
        float innerRadius = outerRadius * 0.72f;
        float holeRadius = outerRadius * 0.34f;
        double step = (Math.PI * 2.0) / teeth;

        NanoVG.nvgBeginPath(vg);
        for (int i = 0; i < teeth; i++) {
            double base = i * step;
            double a0 = base - step * 0.22;
            double a1 = base - step * 0.14;
            double a2 = base + step * 0.14;
            double a3 = base + step * 0.22;

            float x0 = cx + (float) (Math.cos(a0) * innerRadius);
            float y0 = cy + (float) (Math.sin(a0) * innerRadius);
            float x1 = cx + (float) (Math.cos(a1) * outerRadius);
            float y1 = cy + (float) (Math.sin(a1) * outerRadius);
            float x2 = cx + (float) (Math.cos(a2) * outerRadius);
            float y2 = cy + (float) (Math.sin(a2) * outerRadius);
            float x3 = cx + (float) (Math.cos(a3) * innerRadius);
            float y3 = cy + (float) (Math.sin(a3) * innerRadius);

            if (i == 0) {
                NanoVG.nvgMoveTo(vg, x0, y0);
            } else {
                NanoVG.nvgLineTo(vg, x0, y0);
            }
            NanoVG.nvgLineTo(vg, x1, y1);
            NanoVG.nvgLineTo(vg, x2, y2);
            NanoVG.nvgLineTo(vg, x3, y3);
        }
        NanoVG.nvgClosePath(vg);

        NanoVG.nvgCircle(vg, cx, cy, holeRadius);
        NanoVG.nvgPathWinding(vg, NanoVG.NVG_HOLE);

        NanoVG.nvgFillColor(vg, ui.color(argb));
        NanoVG.nvgFill(vg);
    }

    private static String truncateText(UiRenderer ui, String font, float size, String text, float maxWidth) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (ui.measureText(font, size, text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        float ellipsisW = ui.measureText(font, size, ellipsis);
        if (ellipsisW >= maxWidth) {
            return ellipsis;
        }
        int end = text.length();
        while (end > 0 && ui.measureText(font, size, text.substring(0, end)) + ellipsisW > maxWidth) {
            end--;
        }
        return text.substring(0, end) + ellipsis;
    }
}
