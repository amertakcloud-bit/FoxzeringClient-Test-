package com.foxzeringc.client.module.hud;

import com.foxzeringc.client.module.HudModule;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult;

public class CrosshairModule extends HudModule {

    public enum CrosshairStyle {
        PLUS("Plus"),
        DOT("Dot"),
        CIRCLE("Circle"),
        T_SHAPE("T-Shape");

        private final String label;

        CrosshairStyle(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final int OUTLINE_COLOR = 0xCC000000;

    private final Setting.EnumSetting<CrosshairStyle> styleSetting;
    private final Setting.DoubleSetting gapSetting;
    private final Setting.DoubleSetting thicknessSetting;
    private final Setting.DoubleSetting lengthSetting;
    private final Setting.BoolSetting outlineSetting;
    private final Setting.ColorSetting colorSetting;
    private final Setting.BoolSetting dynamicIndicatorSetting;

    public CrosshairModule() {
        super("crosshair", "Crosshair", "Custom flat-design crosshair with dynamic hit indicator");
        setPosition(0.5, 0.5);

        this.styleSetting = registerSetting(Setting.ofEnum(
                "style", "Style", "Crosshair geometry style", CrosshairStyle.PLUS));
        this.gapSetting = registerSetting(Setting.ofDouble(
                "gap", "Gap", "Center gap in pixels", 3.0, 0.0, 16.0, 0.5));
        this.thicknessSetting = registerSetting(Setting.ofDouble(
                "thickness", "Thickness", "Arm/ring stroke thickness in pixels", 2.0, 1.0, 6.0, 0.5));
        this.lengthSetting = registerSetting(Setting.ofDouble(
                "length", "Length", "Arm length or circle radius in pixels", 6.0, 2.0, 20.0, 0.5));
        this.outlineSetting = registerSetting(Setting.bool(
                "outline", "Outline", "Draw crisp 1px dark outline behind crosshair", true));
        this.colorSetting = registerSetting(Setting.color(
                "color", "Color", "Crosshair color", 0xFFF5F5F5));
        this.dynamicIndicatorSetting = registerSetting(Setting.bool(
                "dynamic_indicator", "Dynamic Hit/Cooldown", "Highlight on entity target and show attack cooldown", true));

        setDimensions(24, 24);
    }

    public void renderNanoVg(UiRenderer ui, int screenW, int screenH, float dt) {
        renderCrosshairAtCenter(ui, screenW, screenH, false);
    }

    public void renderPreview(UiRenderer ui, int screenW, int screenH, float dt) {
        renderCrosshairAtCenter(ui, screenW, screenH, true);
    }

    private void renderCrosshairAtCenter(UiRenderer ui, int screenW, int screenH, boolean preview) {
        float cx = screenW * 0.5f;
        float cy = screenH * 0.5f;

        CrosshairStyle style = styleSetting.getValue();
        float gap = gapSetting.getValue().floatValue();
        float thickness = thicknessSetting.getValue().floatValue();
        float length = lengthSetting.getValue().floatValue();
        boolean outline = outlineSetting.getValue();
        int color = colorSetting.getValue();
        boolean dynamic = dynamicIndicatorSetting.getValue();

        float attackCooldown = 1.0f;
        if (!preview && dynamic) {
            Minecraft client = Minecraft.getInstance();
            if (client.hitResult != null && client.hitResult.getType() == HitResult.Type.ENTITY) {
                color = Theme.getActive().accent();
            }
            if (client.player != null) {
                attackCooldown = client.player.getAttackStrengthScale(0.0f);
                if (attackCooldown < 1.0f) {
                    gap += (1.0f - attackCooldown) * 4.0f;
                }
            }
        }

        int boundSize = Math.max(16, Math.round((gap + length) * 2.0f + 4.0f));
        setDimensions(boundSize, boundSize);

        float scale = (float) getScale();
        if (Float.compare(scale, 1.0f) != 0) {
            ui.pushTransform(1.0f, scale, cx, cy);
        }

        switch (style) {
            case DOT -> {
                float r = Math.max(1.0f, thickness);
                if (outline) {
                    ui.drawCircle(cx, cy, r + 1.0f, OUTLINE_COLOR);
                }
                ui.drawCircle(cx, cy, r, color);
            }
            case CIRCLE -> {
                float r = Math.max(2.0f, length + gap * 0.5f);
                if (outline) {
                    ui.drawCircleOutline(cx, cy, r, thickness + 2.0f, OUTLINE_COLOR);
                }
                ui.drawCircleOutline(cx, cy, r, thickness, color);
            }
            case PLUS -> {
                drawArm(ui, cx - gap - length, cy - thickness * 0.5f, length, thickness, outline, color);
                drawArm(ui, cx + gap, cy - thickness * 0.5f, length, thickness, outline, color);
                drawArm(ui, cx - thickness * 0.5f, cy - gap - length, thickness, length, outline, color);
                drawArm(ui, cx - thickness * 0.5f, cy + gap, thickness, length, outline, color);
            }
            case T_SHAPE -> {
                drawArm(ui, cx - gap - length, cy - thickness * 0.5f, length, thickness, outline, color);
                drawArm(ui, cx + gap, cy - thickness * 0.5f, length, thickness, outline, color);
                drawArm(ui, cx - thickness * 0.5f, cy + gap, thickness, length, outline, color);
            }
        }

        if (!preview && dynamic && attackCooldown < 1.0f) {
            float barW = 16.0f;
            float barH = 2.0f;
            float barX = cx - barW * 0.5f;
            float barY = cy + gap + length + 4.0f;
            ui.drawRect(barX - 1.0f, barY - 1.0f, barW + 2.0f, barH + 2.0f, OUTLINE_COLOR);
            ui.drawRect(barX, barY, barW * attackCooldown, barH, Theme.getActive().accent());
        }

        if (Float.compare(scale, 1.0f) != 0) {
            ui.popTransform();
        }
    }

    private static void drawArm(UiRenderer ui, float x, float y, float w, float h, boolean outline, int color) {
        if (outline) {
            ui.drawRect(x - 1.0f, y - 1.0f, w + 2.0f, h + 2.0f, OUTLINE_COLOR);
        }
        ui.drawRect(x, y, w, h, color);
    }
}
