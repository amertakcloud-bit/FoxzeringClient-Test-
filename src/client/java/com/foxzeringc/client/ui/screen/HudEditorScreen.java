package com.foxzeringc.client.ui.screen;

import com.foxzeringc.client.compat.Keys;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.foxzeringc.client.FoxzeringClient;
import com.foxzeringc.client.config.ConfigManager;
import com.foxzeringc.client.module.HudModule;
import com.foxzeringc.client.module.ModuleManager;
import com.foxzeringc.client.module.hud.HudRenderer;
import com.foxzeringc.client.ui.render.AnimationUtil;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HudEditorScreen extends Screen {

    private enum ResizeCorner {
        NONE,
        TOP_LEFT,
        TOP_RIGHT,
        BOTTOM_LEFT,
        BOTTOM_RIGHT
    }

    private record DefaultPos(double x, double y) {
    }

    private record HitRect(float x, float y, float w, float h) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private static final int TOOLBAR_SURFACE = 0xFF1B211B;
    private static final int TOOLBAR_BORDER = 0xFF303830;
    private static final int ACCENT_LIME = 0xFFA3E635;
    private static final float TOOLBAR_RADIUS = 6.0f;
    private static final float TOOLBAR_HEIGHT = 36.0f;
    private static final float TOOLBAR_TOP_MARGIN = 12.0f;

    private static final int GRID_SIZE = 8;
    private static final float SNAP_THRESHOLD = 4.0f;
    private static final float HANDLE_SIZE = 6.0f;
    private static final float HANDLE_HIT_PADDING = 4.0f;

    private static final Map<String, DefaultPos> DEFAULT_POSITIONS = Map.ofEntries(
            Map.entry("fps", new DefaultPos(0.02, 0.02)),
            Map.entry("cps", new DefaultPos(0.02, 0.07)),
            Map.entry("session_timer", new DefaultPos(0.02, 0.10)),
            Map.entry("ping", new DefaultPos(0.02, 0.12)),
            Map.entry("keystrokes", new DefaultPos(0.02, 0.20)),
            Map.entry("potion", new DefaultPos(0.02, 0.35)),
            Map.entry("coordinates", new DefaultPos(0.02, 0.45)),
            Map.entry("armor", new DefaultPos(0.02, 0.70)),
            Map.entry("direction", new DefaultPos(0.45, 0.02)),
            Map.entry("clock", new DefaultPos(0.98, 0.02)),
            Map.entry("item_durability", new DefaultPos(0.98, 0.70)),
            Map.entry("crosshair", new DefaultPos(0.5, 0.5))
    );

    private final AnimationUtil.FrameTimer frameTimer = new AnimationUtil.FrameTimer();

    private int screenW = 1280;
    private int screenH = 720;
    private float pixelRatio = 1.0f;

    private boolean gridEnabled = true;

    private HudModule selectedModule;
    private HudModule hoveredModule;
    private boolean dragging;
    private ResizeCorner activeCorner = ResizeCorner.NONE;

    private double dragOffsetX;
    private double dragOffsetY;

    private double resizeStartScale;
    private float resizeAnchorX;
    private float resizeAnchorY;
    private float resizeBaseW;
    private float resizeBaseH;

    private float activeGuideX = Float.NaN;
    private float activeGuideY = Float.NaN;

    private HudModule contextModule;
    private float contextX;
    private float contextY;
    private HitRect contextToggleRect = new HitRect(0, 0, 0, 0);
    private HitRect contextResetRect = new HitRect(0, 0, 0, 0);
    private HitRect contextMenuRect = new HitRect(0, 0, 0, 0);

    private HitRect toolbarRect = new HitRect(0, 0, 0, 0);
    private HitRect resetAllBtnRect = new HitRect(0, 0, 0, 0);
    private HitRect gridBtnRect = new HitRect(0, 0, 0, 0);
    private HitRect profileBtnRect = new HitRect(0, 0, 0, 0);
    private HitRect saveCloseBtnRect = new HitRect(0, 0, 0, 0);

    public HudEditorScreen() {
        super(Component.literal("Foxzering HUD Editor"));
    }

    @Override
    protected void init() {
        super.init();
        frameTimer.reset();
        updateScreenDimensions();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {

    }

    @Override
    public void onClose() {
        saveConfig();
        super.onClose();
    }

    private void saveConfig() {
        ConfigManager config = FoxzeringClient.getConfigManager();
        if (config != null) {
            config.save();
        }
    }

    private void updateScreenDimensions() {
        Window window = Minecraft.getInstance().getWindow();
        int fbW = Math.max(1, window.getWidth());
        int fbH = Math.max(1, window.getHeight());
        pixelRatio = fbH >= 1800 ? 2.0f : 1.0f;
        screenW = Math.max(1, Math.round(fbW / pixelRatio));
        screenH = Math.max(1, Math.round(fbH / pixelRatio));
    }

    private double toUiMouseX(double guiMouseX) {
        Window window = Minecraft.getInstance().getWindow();
        int guiW = Math.max(1, window.getGuiScaledWidth());
        return guiMouseX * screenW / (double) guiW;
    }

    private double toUiMouseY(double guiMouseY) {
        Window window = Minecraft.getInstance().getWindow();
        int guiH = Math.max(1, window.getGuiScaledHeight());
        return guiMouseY * screenH / (double) guiH;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        updateScreenDimensions();
        float dt = frameTimer.tick();
        double uiMouseX = toUiMouseX(mouseX);
        double uiMouseY = toUiMouseY(mouseY);

        Theme.ThemePreset theme = Theme.getActive();
        ModuleManager manager = FoxzeringClient.getModuleManager();
        List<HudModule> hudModules = manager != null ? manager.getHudModules() : List.of();

        if (!dragging && activeCorner == ResizeCorner.NONE && contextModule == null) {
            hoveredModule = findModuleAt(hudModules, uiMouseX, uiMouseY);
        }

        UiRenderer ui = UiRenderer.getInstance();
        ui.beginFrame(screenW, screenH, pixelRatio);
        try {

            ui.drawRect(0f, 0f, screenW, screenH, 0x48000000);

            if (gridEnabled) {
                renderGrid(ui);
            }

            if (dragging) {
                ui.drawLine(screenW * 0.5f, 0f, screenW * 0.5f, screenH, 1f, 0x26FFFFFF);
                ui.drawLine(0f, screenH * 0.5f, screenW, screenH * 0.5f, 1f, 0x26FFFFFF);
            }

            for (int i = 0, size = hudModules.size(); i < size; i++) {
                HudModule module = hudModules.get(i);
                renderModuleWithBox(ui, module, dt, theme, uiMouseX, uiMouseY);
            }

            if (dragging) {
                if (!Float.isNaN(activeGuideX)) {
                    ui.drawLine(activeGuideX, 0f, activeGuideX, screenH, 1.0f, ACCENT_LIME);
                }
                if (!Float.isNaN(activeGuideY)) {
                    ui.drawLine(0f, activeGuideY, screenW, activeGuideY, 1.0f, ACCENT_LIME);
                }
            }

            renderToolbar(ui, uiMouseX, uiMouseY, theme);

            if (contextModule != null) {
                renderContextMenu(ui, uiMouseX, uiMouseY, theme);
            }
        } finally {
            ui.endFrame();
        }
    }

    private void renderGrid(UiRenderer ui) {
        int gridColor = 0x16303830;
        for (int x = GRID_SIZE; x < screenW; x += GRID_SIZE) {
            ui.drawLine(x, 0f, x, screenH, 1.0f, gridColor);
        }
        for (int y = GRID_SIZE; y < screenH; y += GRID_SIZE) {
            ui.drawLine(0f, y, screenW, y, 1.0f, gridColor);
        }
    }

    private void renderModuleWithBox(UiRenderer ui, HudModule module, float dt, Theme.ThemePreset theme,
                                     double uiMouseX, double uiMouseY) {
        boolean enabled = module.isEnabled();
        if (!enabled) {
            ui.pushTransform(0.45f, 1.0f, 0f, 0f);
        }
        HudRenderer.renderModulePreview(module, ui, screenW, screenH, dt);
        if (!enabled) {
            ui.popTransform();
        }

        float rx = module.getScreenX(screenW);
        float ry = module.getScreenY(screenH);
        float rw = module.getScaledWidth();
        float rh = module.getScaledHeight();

        if (!enabled) {

            ui.drawRect(rx, ry, rw, rh, 0x66101510);
        }

        boolean isSelected = module == selectedModule;
        boolean isHovered = module == hoveredModule;

        if (isSelected || isHovered) {
            ui.drawRect(rx, ry, rw, rh, 0x1FA3E635);
            ui.drawRoundedRectOutline(rx, ry, rw, rh, 0.0f, 1.0f, ACCENT_LIME);
            renderCornerHandles(ui, rx, ry, rw, rh);

            String tag = module.getName() + (enabled ? "" : " (OFF)") + " " + String.format(Locale.ROOT, "%.2fx", module.getScale());
            float tagW = ui.measureText(FontManager.INTER_MEDIUM, 10.5f, tag) + 10f;
            float tagH = 16f;
            float tagX = Math.max(4f, Math.min(screenW - tagW - 4f, rx));
            float tagY = ry - tagH - 4f >= 0 ? ry - tagH - 4f : ry + rh + 4f;
            ui.drawRoundedRect(tagX, tagY, tagW, tagH, 3f, TOOLBAR_SURFACE);
            ui.drawRoundedRectOutline(tagX, tagY, tagW, tagH, 3f, 1f, TOOLBAR_BORDER);
            ui.drawText(FontManager.INTER_MEDIUM, 10.5f, tagX + 5f, tagY + tagH * 0.5f,
                    tag, enabled ? theme.textPrimary() : theme.textSecondary(),
                    UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        } else {
            int boxColor = enabled ? TOOLBAR_BORDER : 0x885C665C;
            ui.drawRoundedRectOutline(rx, ry, rw, rh, 0.0f, 1.0f, boxColor);
        }
    }

    private void renderCornerHandles(UiRenderer ui, float rx, float ry, float rw, float rh) {
        float half = HANDLE_SIZE * 0.5f;
        ui.drawRect(rx - half, ry - half, HANDLE_SIZE, HANDLE_SIZE, ACCENT_LIME);
        ui.drawRect(rx + rw - half, ry - half, HANDLE_SIZE, HANDLE_SIZE, ACCENT_LIME);
        ui.drawRect(rx - half, ry + rh - half, HANDLE_SIZE, HANDLE_SIZE, ACCENT_LIME);
        ui.drawRect(rx + rw - half, ry + rh - half, HANDLE_SIZE, HANDLE_SIZE, ACCENT_LIME);
    }

    private void renderToolbar(UiRenderer ui, double mouseX, double mouseY, Theme.ThemePreset theme) {
        ConfigManager config = FoxzeringClient.getConfigManager();
        String profileName = config != null ? config.getActiveProfile() : ConfigManager.DEFAULT_PROFILE;

        String resetLabel = "Reset All";
        String gridLabel = gridEnabled ? "Grid: ON" : "Grid: OFF";
        String profileLabel = "Profile: " + profileName;
        String saveLabel = "Save & Close";

        float pad = 8.0f;
        float btnH = 24.0f;
        float gap = 6.0f;

        float resetW = ui.measureText(FontManager.INTER_MEDIUM, 11.5f, resetLabel) + 18f;
        float gridW = ui.measureText(FontManager.INTER_MEDIUM, 11.5f, gridLabel) + 18f;
        float profileW = ui.measureText(FontManager.INTER_MEDIUM, 11.5f, profileLabel) + 18f;
        float saveW = ui.measureText(FontManager.INTER_SEMIBOLD, 11.5f, saveLabel) + 20f;

        float totalW = pad * 2 + resetW + gridW + profileW + saveW + gap * 3;
        float barX = Math.round((screenW - totalW) * 0.5f);
        float barY = TOOLBAR_TOP_MARGIN;
        toolbarRect = new HitRect(barX, barY, totalW, TOOLBAR_HEIGHT);

        ui.drawRoundedRect(barX, barY, totalW, TOOLBAR_HEIGHT, TOOLBAR_RADIUS, TOOLBAR_SURFACE);
        ui.drawRoundedRectOutline(barX, barY, totalW, TOOLBAR_HEIGHT, TOOLBAR_RADIUS, 1.0f, TOOLBAR_BORDER);

        float bx = barX + pad;
        float by = barY + (TOOLBAR_HEIGHT - btnH) * 0.5f;

        resetAllBtnRect = new HitRect(bx, by, resetW, btnH);
        drawToolbarButton(ui, resetAllBtnRect, resetLabel, false, resetAllBtnRect.contains(mouseX, mouseY), theme, false);
        bx += resetW + gap;

        gridBtnRect = new HitRect(bx, by, gridW, btnH);
        drawToolbarButton(ui, gridBtnRect, gridLabel, gridEnabled, gridBtnRect.contains(mouseX, mouseY), theme, false);
        bx += gridW + gap;

        profileBtnRect = new HitRect(bx, by, profileW, btnH);
        drawToolbarButton(ui, profileBtnRect, profileLabel, false, profileBtnRect.contains(mouseX, mouseY), theme, false);
        bx += profileW + gap;

        saveCloseBtnRect = new HitRect(bx, by, saveW, btnH);
        drawToolbarButton(ui, saveCloseBtnRect, saveLabel, true, saveCloseBtnRect.contains(mouseX, mouseY), theme, true);
    }

    private void drawToolbarButton(UiRenderer ui, HitRect rect, String label, boolean active,
                                   boolean hovered, Theme.ThemePreset theme, boolean primary) {
        int bg;
        int border;
        int textColor;

        if (primary) {
            bg = hovered ? theme.accentHover() : ACCENT_LIME;
            border = bg;
            textColor = 0xFF101510;
        } else if (active) {
            bg = theme.accentSubtle();
            border = ACCENT_LIME;
            textColor = ACCENT_LIME;
        } else {
            bg = hovered ? theme.surfaceElevated() : theme.surfacePressed();
            border = hovered ? theme.borderHover() : TOOLBAR_BORDER;
            textColor = hovered ? theme.textPrimary() : theme.textSecondary();
        }

        ui.drawRoundedRect(rect.x(), rect.y(), rect.w(), rect.h(), 4.0f, bg);
        ui.drawRoundedRectOutline(rect.x(), rect.y(), rect.w(), rect.h(), 4.0f, 1.0f, border);
        String font = primary ? FontManager.INTER_SEMIBOLD : FontManager.INTER_MEDIUM;
        ui.drawText(font, 11.5f, rect.x() + rect.w() * 0.5f, rect.y() + rect.h() * 0.5f,
                label, textColor, UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
    }

    private void renderContextMenu(UiRenderer ui, double mouseX, double mouseY, Theme.ThemePreset theme) {
        String toggleLabel = contextModule.isEnabled() ? "Disable " + contextModule.getName()
                : "Enable " + contextModule.getName();
        String resetLabel = "Reset Position & Scale";

        float w = Math.max(
                ui.measureText(FontManager.INTER_MEDIUM, 11.5f, toggleLabel),
                ui.measureText(FontManager.INTER_MEDIUM, 11.5f, resetLabel)
        ) + 24f;
        float itemH = 26f;
        float pad = 4f;
        float h = pad * 2 + itemH * 2 + 2f;

        float mx = Math.max(4f, Math.min(screenW - w - 4f, contextX));
        float my = Math.max(4f, Math.min(screenH - h - 4f, contextY));

        contextMenuRect = new HitRect(mx, my, w, h);
        contextToggleRect = new HitRect(mx + pad, my + pad, w - pad * 2, itemH);
        contextResetRect = new HitRect(mx + pad, my + pad + itemH + 2f, w - pad * 2, itemH);

        ui.drawRoundedRect(mx, my, w, h, 6f, TOOLBAR_SURFACE);
        ui.drawRoundedRectOutline(mx, my, w, h, 6f, 1f, TOOLBAR_BORDER);

        drawContextItem(ui, contextToggleRect, toggleLabel, contextToggleRect.contains(mouseX, mouseY), theme);
        drawContextItem(ui, contextResetRect, resetLabel, contextResetRect.contains(mouseX, mouseY), theme);
    }

    private void drawContextItem(UiRenderer ui, HitRect rect, String label, boolean hovered, Theme.ThemePreset theme) {
        if (hovered) {
            ui.drawRoundedRect(rect.x(), rect.y(), rect.w(), rect.h(), 4f, theme.surfaceElevated());
        }
        ui.drawText(FontManager.INTER_MEDIUM, 11.5f, rect.x() + 8f, rect.y() + rect.h() * 0.5f,
                label, hovered ? theme.textPrimary() : theme.textSecondary(),
                UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        updateScreenDimensions();
        double mx = toUiMouseX(event.x());
        double my = toUiMouseY(event.y());
        int button = event.button();

        if (contextModule != null) {
            if (button == Keys.MOUSE_LEFT) {
                if (contextToggleRect.contains(mx, my)) {
                    contextModule.toggle();
                    contextModule = null;
                    return true;
                }
                if (contextResetRect.contains(mx, my)) {
                    resetModuleLayout(contextModule);
                    contextModule = null;
                    return true;
                }
            }
            if (!contextMenuRect.contains(mx, my)) {
                contextModule = null;
            } else {
                return true;
            }
        }

        if (button == Keys.MOUSE_LEFT && toolbarRect.contains(mx, my)) {
            if (resetAllBtnRect.contains(mx, my)) {
                resetAllModules();
                return true;
            }
            if (gridBtnRect.contains(mx, my)) {
                gridEnabled = !gridEnabled;
                return true;
            }
            if (profileBtnRect.contains(mx, my)) {
                ConfigManager config = FoxzeringClient.getConfigManager();
                if (config != null) {
                    config.cycleProfile();
                }
                return true;
            }
            if (saveCloseBtnRect.contains(mx, my)) {
                saveConfig();
                Minecraft.getInstance().gui.setScreen(null);
                return true;
            }
            return true;
        }

        ModuleManager manager = FoxzeringClient.getModuleManager();
        List<HudModule> hudModules = manager != null ? manager.getHudModules() : List.of();

        if (button == Keys.MOUSE_LEFT) {

            HudModule handleTarget = selectedModule != null ? selectedModule : hoveredModule;
            if (handleTarget != null) {
                ResizeCorner corner = hitTestCorner(handleTarget, mx, my);
                if (corner != ResizeCorner.NONE) {
                    beginResize(handleTarget, corner);
                    return true;
                }
            }

            HudModule hit = findModuleAt(hudModules, mx, my);
            if (hit != null) {
                ResizeCorner corner = hitTestCorner(hit, mx, my);
                if (corner != ResizeCorner.NONE) {
                    beginResize(hit, corner);
                    return true;
                }

                selectedModule = hit;
                hoveredModule = hit;
                dragging = true;
                activeCorner = ResizeCorner.NONE;
                dragOffsetX = mx - hit.getScreenX(screenW);
                dragOffsetY = my - hit.getScreenY(screenH);
                activeGuideX = Float.NaN;
                activeGuideY = Float.NaN;
                return true;
            }

            selectedModule = null;
        } else if (button == Keys.MOUSE_RIGHT) {
            HudModule hit = findModuleAt(hudModules, mx, my);
            if (hit != null) {
                selectedModule = hit;
                contextModule = hit;
                contextX = (float) mx;
                contextY = (float) my;
                return true;
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (event.button() != Keys.MOUSE_LEFT || selectedModule == null) {
            return super.mouseDragged(event, deltaX, deltaY);
        }

        updateScreenDimensions();
        double mx = toUiMouseX(event.x());
        double my = toUiMouseY(event.y());

        if (activeCorner != ResizeCorner.NONE) {
            updateResize(selectedModule, mx, my);
            return true;
        }

        if (dragging) {
            updateDrag(selectedModule, mx, my);
            return true;
        }

        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == Keys.MOUSE_LEFT) {
            dragging = false;
            activeCorner = ResizeCorner.NONE;
            activeGuideX = Float.NaN;
            activeGuideY = Float.NaN;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == Keys.KEY_ESCAPE) {
            if (contextModule != null) {
                contextModule = null;
                return true;
            }
            saveConfig();
            Minecraft.getInstance().gui.setScreen(null);
            return true;
        }
        return super.keyPressed(event);
    }

    private void beginResize(HudModule module, ResizeCorner corner) {
        selectedModule = module;
        hoveredModule = module;
        activeCorner = corner;
        dragging = false;

        float rx = module.getScreenX(screenW);
        float ry = module.getScreenY(screenH);
        float rw = module.getScaledWidth();
        float rh = module.getScaledHeight();

        resizeStartScale = module.getScale();
        resizeBaseW = Math.max(1.0f, module.getWidth());
        resizeBaseH = Math.max(1.0f, module.getHeight());

        switch (corner) {
            case BOTTOM_RIGHT -> {
                resizeAnchorX = rx;
                resizeAnchorY = ry;
            }
            case BOTTOM_LEFT -> {
                resizeAnchorX = rx + rw;
                resizeAnchorY = ry;
            }
            case TOP_RIGHT -> {
                resizeAnchorX = rx;
                resizeAnchorY = ry + rh;
            }
            case TOP_LEFT -> {
                resizeAnchorX = rx + rw;
                resizeAnchorY = ry + rh;
            }
            default -> {
            }
        }
    }

    private void updateResize(HudModule module, double mx, double my) {
        double targetW = Math.max(8.0, Math.abs(mx - resizeAnchorX));
        double targetH = Math.max(8.0, Math.abs(my - resizeAnchorY));

        double scaleX = targetW / resizeBaseW;
        double scaleY = targetH / resizeBaseH;
        double newScale = Math.max(HudModule.MIN_SCALE, Math.min(HudModule.MAX_SCALE, (scaleX + scaleY) * 0.5));
        newScale = Math.round(newScale * 20.0) / 20.0;
        module.setScale(newScale);

        float newW = module.getScaledWidth();
        float newH = module.getScaledHeight();
        int maxX = Math.max(0, screenW - (int) newW);
        int maxY = Math.max(0, screenH - (int) newH);

        double posX = switch (activeCorner) {
            case TOP_LEFT, BOTTOM_LEFT -> resizeAnchorX - newW;
            default -> resizeAnchorX;
        };
        double posY = switch (activeCorner) {
            case TOP_LEFT, TOP_RIGHT -> resizeAnchorY - newH;
            default -> resizeAnchorY;
        };

        posX = Math.max(0.0, Math.min(maxX, posX));
        posY = Math.max(0.0, Math.min(maxY, posY));
        module.setPosition(maxX > 0 ? posX / maxX : 0.0, maxY > 0 ? posY / maxY : 0.0);
    }

    private void updateDrag(HudModule module, double mx, double my) {
        int rw = module.getScaledWidth();
        int rh = module.getScaledHeight();
        int maxX = Math.max(0, screenW - rw);
        int maxY = Math.max(0, screenH - rh);

        double rawX = mx - dragOffsetX;
        double rawY = my - dragOffsetY;

        if (gridEnabled) {
            rawX = Math.round(rawX / GRID_SIZE) * (double) GRID_SIZE;
            rawY = Math.round(rawY / GRID_SIZE) * (double) GRID_SIZE;
        }

        activeGuideX = Float.NaN;
        activeGuideY = Float.NaN;
        double bestDistX = SNAP_THRESHOLD + 0.001;
        double bestDistY = SNAP_THRESHOLD + 0.001;

        float screenCenterX = screenW * 0.5f;
        float screenCenterY = screenH * 0.5f;

        double dCenter = Math.abs((rawX + rw * 0.5) - screenCenterX);
        if (dCenter < bestDistX) {
            bestDistX = dCenter;
            rawX = screenCenterX - rw * 0.5;
            activeGuideX = screenCenterX;
        }
        double dLeftCenter = Math.abs(rawX - screenCenterX);
        if (dLeftCenter < bestDistX) {
            bestDistX = dLeftCenter;
            rawX = screenCenterX;
            activeGuideX = screenCenterX;
        }
        double dRightCenter = Math.abs((rawX + rw) - screenCenterX);
        if (dRightCenter < bestDistX) {
            bestDistX = dRightCenter;
            rawX = screenCenterX - rw;
            activeGuideX = screenCenterX;
        }

        double dCenterY = Math.abs((rawY + rh * 0.5) - screenCenterY);
        if (dCenterY < bestDistY) {
            bestDistY = dCenterY;
            rawY = screenCenterY - rh * 0.5;
            activeGuideY = screenCenterY;
        }
        double dTopCenter = Math.abs(rawY - screenCenterY);
        if (dTopCenter < bestDistY) {
            bestDistY = dTopCenter;
            rawY = screenCenterY;
            activeGuideY = screenCenterY;
        }
        double dBottomCenter = Math.abs((rawY + rh) - screenCenterY);
        if (dBottomCenter < bestDistY) {
            bestDistY = dBottomCenter;
            rawY = screenCenterY - rh;
            activeGuideY = screenCenterY;
        }

        ModuleManager manager = FoxzeringClient.getModuleManager();
        if (manager != null) {
            List<HudModule> others = manager.getHudModules();
            for (int i = 0, size = others.size(); i < size; i++) {
                HudModule other = others.get(i);
                if (other == module) {
                    continue;
                }
                float ox = other.getScreenX(screenW);
                float oy = other.getScreenY(screenH);
                float ow = other.getScaledWidth();
                float oh = other.getScaledHeight();

                double[] xTargets = {ox, ox + ow, ox - rw, ox + ow - rw, ox + ow * 0.5 - rw * 0.5};
                float[] xLines = {ox, ox + ow, ox, ox + ow, ox + ow * 0.5f};
                for (int k = 0; k < xTargets.length; k++) {
                    double dist = Math.abs(rawX - xTargets[k]);
                    if (dist < bestDistX) {
                        bestDistX = dist;
                        rawX = xTargets[k];
                        activeGuideX = xLines[k];
                    }
                }

                double[] yTargets = {oy, oy + oh, oy - rh, oy + oh - rh, oy + oh * 0.5 - rh * 0.5};
                float[] yLines = {oy, oy + oh, oy, oy + oh, oy + oh * 0.5f};
                for (int k = 0; k < yTargets.length; k++) {
                    double dist = Math.abs(rawY - yTargets[k]);
                    if (dist < bestDistY) {
                        bestDistY = dist;
                        rawY = yTargets[k];
                        activeGuideY = yLines[k];
                    }
                }
            }
        }

        double clampedX = Math.max(0.0, Math.min(maxX, rawX));
        double clampedY = Math.max(0.0, Math.min(maxY, rawY));

        module.setPosition(
                maxX > 0 ? clampedX / maxX : 0.0,
                maxY > 0 ? clampedY / maxY : 0.0
        );
    }

    private ResizeCorner hitTestCorner(HudModule module, double mx, double my) {
        float rx = module.getScreenX(screenW);
        float ry = module.getScreenY(screenH);
        float rw = module.getScaledWidth();
        float rh = module.getScaledHeight();
        float r = HANDLE_SIZE * 0.5f + HANDLE_HIT_PADDING;

        if (Math.abs(mx - rx) <= r && Math.abs(my - ry) <= r) {
            return ResizeCorner.TOP_LEFT;
        }
        if (Math.abs(mx - (rx + rw)) <= r && Math.abs(my - ry) <= r) {
            return ResizeCorner.TOP_RIGHT;
        }
        if (Math.abs(mx - rx) <= r && Math.abs(my - (ry + rh)) <= r) {
            return ResizeCorner.BOTTOM_LEFT;
        }
        if (Math.abs(mx - (rx + rw)) <= r && Math.abs(my - (ry + rh)) <= r) {
            return ResizeCorner.BOTTOM_RIGHT;
        }
        return ResizeCorner.NONE;
    }

    private HudModule findModuleAt(List<HudModule> modules, double mx, double my) {
        for (int i = modules.size() - 1; i >= 0; i--) {
            HudModule module = modules.get(i);
            float rx = module.getScreenX(screenW);
            float ry = module.getScreenY(screenH);
            float rw = module.getScaledWidth();
            float rh = module.getScaledHeight();
            if (mx >= rx && mx <= rx + rw && my >= ry && my <= ry + rh) {
                return module;
            }
        }
        return null;
    }

    private void resetModuleLayout(HudModule module) {
        DefaultPos pos = DEFAULT_POSITIONS.getOrDefault(module.getId(), new DefaultPos(0.02, 0.02));
        module.setPosition(pos.x(), pos.y());
        module.setScale(1.0);
    }

    private void resetAllModules() {
        ModuleManager manager = FoxzeringClient.getModuleManager();
        if (manager == null) {
            return;
        }
        List<HudModule> hudModules = manager.getHudModules();
        for (int i = 0, size = hudModules.size(); i < size; i++) {
            resetModuleLayout(hudModules.get(i));
        }
    }
}
