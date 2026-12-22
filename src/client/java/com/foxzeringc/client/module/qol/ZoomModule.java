package com.foxzeringc.client.module.qol;

import com.foxzeringc.client.module.Module;
import com.foxzeringc.client.module.Setting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class ZoomModule extends Module {

    public enum ZoomMode {
        HOLD,
        TOGGLE
    }

    private static final double MIN_ZOOM_FOV = 5.0;
    private static final double SCROLL_STEP = 3.0;

    private static ZoomModule instance;

    private final Setting.EnumSetting<ZoomMode> mode;
    private final Setting.DoubleSetting targetFov;
    private final Setting.BoolSetting smoothZoom;
    private final Setting.DoubleSetting smoothSpeed;
    private final Setting.BoolSetting scrollToZoom;
    private final Setting.BoolSetting scaleSensitivity;

    private boolean zoomActive = false;
    private double scrollOffset = 0.0;
    private float currentFov = 70.0f;
    private float lastBaseFov = 70.0f;
    private long lastNanoTime = 0L;

    public ZoomModule() {
        super("zoom", "Zoom", "Smooth camera zoom with scroll wheel adjustment and sensitivity scaling.", Category.QOL);
        instance = this;
        setEnabled(true);

        this.mode = registerSetting(Setting.ofEnum(
                "mode",
                "Mode",
                "Hold key to zoom or press to toggle zoom",
                ZoomMode.HOLD
        ));
        this.targetFov = registerSetting(Setting.ofDouble(
                "target_fov",
                "Target FOV",
                "Target field of view while zoomed in",
                30.0,
                10.0,
                60.0,
                1.0
        ));
        this.smoothZoom = registerSetting(Setting.bool(
                "smooth_zoom",
                "Smooth Zoom",
                "Smoothly interpolate FOV when entering and exiting zoom",
                true
        ));
        this.smoothSpeed = registerSetting(Setting.ofDouble(
                "smooth_speed",
                "Smooth Speed",
                "Interpolation speed for smooth zoom transitions",
                12.0,
                1.0,
                30.0,
                0.5
        ));
        this.scrollToZoom = registerSetting(Setting.bool(
                "scroll_to_zoom",
                "Scroll to Zoom",
                "Adjust zoom magnification using the mouse scroll wheel",
                true
        ));
        this.scaleSensitivity = registerSetting(Setting.bool(
                "scale_sensitivity",
                "Scale Sensitivity",
                "Scale mouse sensitivity proportionally to zoom magnification",
                true
        ));
    }

    @Override
    protected void onDisable() {
        zoomActive = false;
        scrollOffset = 0.0;
    }

    public static void handleZoomKey(Minecraft client, KeyMapping zoomKey) {
        if (instance == null || zoomKey == null) {
            return;
        }
        if (!instance.isEnabled() || client == null || client.player == null) {
            while (zoomKey.consumeClick()) {

            }
            instance.zoomActive = false;
            instance.scrollOffset = 0.0;
            return;
        }

        if (client.gui.screen() != null) {
            while (zoomKey.consumeClick()) {

            }
            if (instance.mode.getValue() == ZoomMode.HOLD) {
                instance.zoomActive = false;
                instance.scrollOffset = 0.0;
            }
            return;
        }

        if (instance.mode.getValue() == ZoomMode.HOLD) {
            while (zoomKey.consumeClick()) {

            }
            boolean down = zoomKey.isDown();
            if (down != instance.zoomActive) {
                instance.zoomActive = down;
                instance.scrollOffset = 0.0;
            }
        } else {
            while (zoomKey.consumeClick()) {
                instance.zoomActive = !instance.zoomActive;
                instance.scrollOffset = 0.0;
            }
        }
    }

    public static float applyZoomFov(float originalFov) {
        if (instance == null) {
            return originalFov;
        }
        instance.lastBaseFov = originalFov;

        long now = System.nanoTime();
        float dt = instance.lastNanoTime == 0L
                ? 0.016f
                : (float) ((now - instance.lastNanoTime) / 1_000_000_000.0);
        instance.lastNanoTime = now;
        if (dt < 0.0f) {
            dt = 0.0f;
        } else if (dt > 0.1f) {
            dt = 0.1f;
        }

        float target = originalFov;
        if (instance.isEnabled() && instance.zoomActive) {
            double maxFov = Math.max(10.0, originalFov - 2.0);
            double desired = instance.targetFov.getValue() + instance.scrollOffset;
            double clamped = Math.max(MIN_ZOOM_FOV, Math.min(maxFov, desired));
            target = (float) clamped;
        }

        if (instance.smoothZoom.getValue()) {
            float alpha = 1.0f - (float) Math.exp(-instance.smoothSpeed.getValue() * dt);
            instance.currentFov += (target - instance.currentFov) * alpha;
            if (!instance.zoomActive && Math.abs(instance.currentFov - originalFov) < 0.05f) {
                instance.currentFov = originalFov;
            }
        } else {
            instance.currentFov = target;
        }

        return instance.currentFov;
    }

    public static boolean onMouseScroll(double vertical) {
        if (instance == null || !instance.isEnabled() || !instance.zoomActive || !instance.scrollToZoom.getValue()) {
            return false;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.gui.screen() != null) {
            return false;
        }
        double baseTarget = instance.targetFov.getValue();
        double maxFov = Math.max(10.0, instance.lastBaseFov - 2.0);
        double minOffset = MIN_ZOOM_FOV - baseTarget;
        double maxOffset = maxFov - baseTarget;

        instance.scrollOffset = Math.max(minOffset, Math.min(maxOffset, instance.scrollOffset - vertical * SCROLL_STEP));
        return true;
    }

    public static boolean isZooming() {
        return instance != null && instance.isEnabled() && instance.zoomActive;
    }

    public static boolean isScaleSensitivity() {
        return instance != null && instance.scaleSensitivity.getValue();
    }

    public static float getSensitivityScale() {
        if (!isZooming() || !isScaleSensitivity()) {
            return 1.0f;
        }
        float base = Math.max(1.0f, instance.lastBaseFov);
        float ratio = instance.currentFov / base;
        return Math.max(0.05f, Math.min(1.0f, ratio));
    }
}
