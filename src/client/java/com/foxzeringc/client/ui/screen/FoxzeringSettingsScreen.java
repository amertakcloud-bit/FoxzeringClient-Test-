package com.foxzeringc.client.ui.screen;

import com.foxzeringc.client.compat.Keys;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.foxzeringc.client.FoxzeringClient;
import com.foxzeringc.client.config.ConfigManager;
import com.foxzeringc.client.module.Module;
import com.foxzeringc.client.module.ModuleManager;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.AnimationUtil;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import com.foxzeringc.client.ui.widget.ColorPickerWidget;
import com.foxzeringc.client.ui.widget.EnumCycleWidget;
import com.foxzeringc.client.ui.widget.KeybindWidget;
import com.foxzeringc.client.ui.widget.ModuleCardWidget;
import com.foxzeringc.client.ui.widget.SliderWidget;
import com.foxzeringc.client.ui.widget.FoxzeringWidget;
import com.foxzeringc.client.ui.widget.ToggleWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public class FoxzeringSettingsScreen extends Screen {

    private enum SidebarTab {
        ALL_MODULES("All Modules", null),
        HUD("HUD", Module.Category.HUD),
        VISUALS("Visuals", Module.Category.VISUALS),
        QOL("Quality of Life", Module.Category.QOL),
        APPEARANCE("Appearance", null),
        PROFILES("Profiles", null),
        SETTINGS("Settings", null);

        private final String label;
        private final Module.Category category;

        SidebarTab(String label, Module.Category category) {
            this.label = label;
            this.category = category;
        }

        public String getLabel() {
            return label;
        }

        public Module.Category getCategory() {
            return category;
        }

        public boolean isModuleTab() {
            return this == ALL_MODULES || category != null;
        }
    }

    private record SettingRow(Setting<?> setting, FoxzeringWidget widget) {
    }

    private record HitRect(float x, float y, float w, float h) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private static final float WINDOW_RADIUS = 10f;
    private static final float SIDEBAR_WIDTH = 180f;
    private static final float TOP_BAR_HEIGHT = 54f;
    private static final float SIDEBAR_ITEM_HEIGHT = 34f;
    private static final float SIDEBAR_ITEM_GAP = 4f;
    private static final float SIDEBAR_START_Y = 74f;
    private static final float CONTENT_PADDING = 20f;
    private static final float CARD_HEIGHT = 84f;
    private static final float CARD_GAP = 12f;

    private static final Pattern SAFE_PROFILE_CHAR = Pattern.compile("[a-zA-Z0-9_-]");

    private final AnimationUtil.FrameTimer frameTimer = new AnimationUtil.FrameTimer();
    private final AnimationUtil.SmoothValue openAnim = new AnimationUtil.SmoothValue(0f, 150f);
    private final AnimationUtil.SmoothValue activeBarY = new AnimationUtil.SmoothValue(SIDEBAR_START_Y, 160f);
    private final AnimationUtil.KineticScroller gridScroller = new AnimationUtil.KineticScroller();
    private final AnimationUtil.KineticScroller detailScroller = new AnimationUtil.KineticScroller();
    private final AnimationUtil.KineticScroller profileScroller = new AnimationUtil.KineticScroller();

    private SidebarTab activeTab = SidebarTab.ALL_MODULES;
    private Module selectedModule;
    private boolean closing;
    private boolean dirtyConfig;

    private String searchQuery = "";
    private boolean searchFocused;
    private final AnimationUtil.SmoothValue searchFocusAnim = new AnimationUtil.SmoothValue(0f, 120f);

    private String newProfileName = "";
    private boolean newProfileFocused;
    private String statusBanner = "";
    private float statusBannerTimer;

    private final List<ModuleCardWidget> moduleCards = new ArrayList<>();
    private final List<SettingRow> settingRows = new ArrayList<>();
    private ToggleWidget moduleDetailToggle;
    private KeybindWidget moduleDetailKeybind;

    private int logicalWidth;
    private int logicalHeight;
    private float pixelRatio = 1.0f;
    private float winX;
    private float winY;
    private float winW;
    private float winH;

    private final HitRect[] sidebarRects = new HitRect[SidebarTab.values().length];
    private HitRect searchBarRect = new HitRect(0, 0, 0, 0);
    private HitRect searchClearRect = new HitRect(0, 0, 0, 0);
    private HitRect backButtonRect = new HitRect(0, 0, 0, 0);
    private HitRect resetButtonRect = new HitRect(0, 0, 0, 0);
    private HitRect contentViewportRect = new HitRect(0, 0, 0, 0);

    private final List<HitRect> themeCardRects = new ArrayList<>();
    private final List<HitRect> profileSwitchRects = new ArrayList<>();
    private final List<HitRect> profileDeleteRects = new ArrayList<>();
    private HitRect newProfileInputRect = new HitRect(0, 0, 0, 0);
    private HitRect createProfileBtnRect = new HitRect(0, 0, 0, 0);
    private HitRect exportBase64BtnRect = new HitRect(0, 0, 0, 0);
    private HitRect importBase64BtnRect = new HitRect(0, 0, 0, 0);
    private HitRect saveNowBtnRect = new HitRect(0, 0, 0, 0);
    private HitRect openFolderBtnRect = new HitRect(0, 0, 0, 0);
    private HitRect openScreenshotsBtnRect = new HitRect(0, 0, 0, 0);

    private String pendingTooltip;

    public FoxzeringSettingsScreen() {
        super(Component.literal("Foxzering Settings"));
    }

    @Override
    protected void init() {
        super.init();
        closing = false;
        frameTimer.reset();
        openAnim.snap(0f);
        openAnim.setTarget(1f);
        activeBarY.snap(getSidebarItemY(activeTab.ordinal()));
        rebuildModuleCards();
        if (selectedModule != null) {
            rebuildModuleDetailWidgets();
        }
    }

    @Override
    public void resize(int width, int height) {
        this.width = width;
        this.height = height;
        updateViewportMetrics();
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
        saveIfNeeded(true);
        super.onClose();
    }

    private void beginClose() {
        if (!closing) {
            closing = true;
            openAnim.setTarget(0f);
            saveIfNeeded(true);
        }
    }

    private void saveIfNeeded(boolean force) {
        if (force || dirtyConfig) {
            ConfigManager config = FoxzeringClient.getConfigManager();
            if (config != null) {
                config.save();
            }
            dirtyConfig = false;
        }
    }

    private void markDirtyAndSave() {
        dirtyConfig = true;
        saveIfNeeded(true);
    }

    private void updateViewportMetrics() {
        Window window = Minecraft.getInstance().getWindow();
        int fbW = Math.max(1, window.getWidth());
        int fbH = Math.max(1, window.getHeight());

        pixelRatio = fbH >= 1800 ? 2.0f : 1.0f;
        logicalWidth = Math.max(1, Math.round(fbW / pixelRatio));
        logicalHeight = Math.max(1, Math.round(fbH / pixelRatio));

        winW = AnimationUtil.clamp(logicalWidth * 0.68f, Math.min(680f, logicalWidth - 32f), Math.min(960f, logicalWidth - 32f));
        winH = AnimationUtil.clamp(logicalHeight * 0.74f, Math.min(460f, logicalHeight - 32f), Math.min(640f, logicalHeight - 32f));
        winX = Math.round((logicalWidth - winW) * 0.5f);
        winY = Math.round((logicalHeight - winH) * 0.5f);
    }

    private double toUiMouseX(double guiMouseX) {
        Window window = Minecraft.getInstance().getWindow();
        int guiW = Math.max(1, window.getGuiScaledWidth());
        return guiMouseX * logicalWidth / guiW;
    }

    private double toUiMouseY(double guiMouseY) {
        Window window = Minecraft.getInstance().getWindow();
        int guiH = Math.max(1, window.getGuiScaledHeight());
        return guiMouseY * logicalHeight / guiH;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        updateViewportMetrics();

        float dt = frameTimer.tick();
        if (statusBannerTimer > 0f) {
            statusBannerTimer = Math.max(0f, statusBannerTimer - dt);
        }

        float openT = openAnim.update(dt);
        if (closing && !openAnim.isAnimating() && openT <= 0.01f) {
            Minecraft.getInstance().gui.setScreen(null);
            return;
        }

        double uiMouseX = toUiMouseX(mouseX);
        double uiMouseY = toUiMouseY(mouseY);
        pendingTooltip = null;

        Theme.ThemePreset theme = Theme.getActive();
        UiRenderer ui = UiRenderer.getInstance();
        ui.beginFrame(logicalWidth, logicalHeight, pixelRatio);
        try {

            ui.drawRect(0f, 0f, logicalWidth, logicalHeight, withAlpha(0xFF000000, openT * 0.55f));

            float scale = AnimationUtil.lerp(0.97f, 1.0f, openT);
            ui.pushTransform(openT, scale, winX + winW * 0.5f, winY + winH * 0.5f);

            ui.drawRoundedRect(winX, winY, winW, winH, WINDOW_RADIUS, theme.canvas());

            renderSidebar(ui, uiMouseX, uiMouseY, dt, theme);
            renderTopBar(ui, uiMouseX, uiMouseY, dt, theme);
            renderContent(ui, uiMouseX, uiMouseY, dt, theme);

            ui.drawRoundedRectOutline(winX, winY, winW, winH, WINDOW_RADIUS, 1f, theme.border());

            if (pendingTooltip != null && !pendingTooltip.isEmpty()) {
                renderTooltip(ui, uiMouseX, uiMouseY, pendingTooltip, theme);
            }

            ui.popTransform();
        } finally {
            ui.endFrame();
        }
    }

    private float getSidebarItemY(int index) {
        return winY + SIDEBAR_START_Y + index * (SIDEBAR_ITEM_HEIGHT + SIDEBAR_ITEM_GAP);
    }

    private void renderSidebar(UiRenderer ui, double mouseX, double mouseY, float dt, Theme.ThemePreset theme) {
        ui.pushScissor(winX, winY, SIDEBAR_WIDTH, winH);
        ui.drawRoundedRect(winX, winY, SIDEBAR_WIDTH + WINDOW_RADIUS, winH, WINDOW_RADIUS, theme.surface());
        ui.popScissor();

        ui.drawLine(winX + SIDEBAR_WIDTH, winY + 1f, winX + SIDEBAR_WIDTH, winY + winH - 1f, 1f, theme.border());

        ui.drawText(FontManager.INTER_SEMIBOLD, 15f, winX + 18f, winY + 24f, "FOXZERING",
                theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        ui.drawText(FontManager.MONO_REGULAR, 10f, winX + 18f, winY + 42f, "CLIENT  1.21.11",
                theme.textMuted(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        activeBarY.setTarget(getSidebarItemY(activeTab.ordinal()));
        float barY = activeBarY.update(dt);

        SidebarTab[] tabs = SidebarTab.values();
        float itemX = winX + 10f;
        float itemW = SIDEBAR_WIDTH - 20f;

        for (int i = 0; i < tabs.length; i++) {
            SidebarTab tab = tabs[i];
            float itemY = getSidebarItemY(i);
            HitRect rect = new HitRect(itemX, itemY, itemW, SIDEBAR_ITEM_HEIGHT);
            sidebarRects[i] = rect;

            boolean isActive = tab == activeTab;
            boolean hovered = rect.contains(mouseX, mouseY);

            if (isActive) {
                ui.drawRoundedRect(itemX, itemY, itemW, SIDEBAR_ITEM_HEIGHT, 6f, theme.accentSubtle());
            } else if (hovered) {
                ui.drawRoundedRect(itemX, itemY, itemW, SIDEBAR_ITEM_HEIGHT, 6f, theme.surfaceElevated());
            }

            int textColor = isActive ? theme.accent() : (hovered ? theme.textPrimary() : theme.textSecondary());
            String font = isActive ? FontManager.INTER_MEDIUM : FontManager.INTER_REGULAR;
            ui.drawText(font, 12.5f, itemX + 14f, itemY + SIDEBAR_ITEM_HEIGHT * 0.5f,
                    tab.getLabel(), textColor, UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        }

        ui.drawRoundedRect(winX + 2f, barY + 6f, 3f, SIDEBAR_ITEM_HEIGHT - 12f, 1.5f, theme.accent());

        ConfigManager config = FoxzeringClient.getConfigManager();
        String profile = config != null ? config.getActiveProfile() : ConfigManager.DEFAULT_PROFILE;
        float footerY = winY + winH - 36f;
        ui.drawLine(winX + 14f, footerY - 8f, winX + SIDEBAR_WIDTH - 14f, footerY - 8f, 1f, theme.border());
        ui.drawText(FontManager.INTER_REGULAR, 10f, winX + 18f, footerY + 2f, "PROFILE",
                theme.textMuted(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        ui.drawText(FontManager.MONO_MEDIUM, 11f, winX + 18f, footerY + 16f, profile,
                theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
    }

    private void renderTopBar(UiRenderer ui, double mouseX, double mouseY, float dt, Theme.ThemePreset theme) {
        float topX = winX + SIDEBAR_WIDTH;
        float topW = winW - SIDEBAR_WIDTH;
        ui.drawLine(topX, winY + TOP_BAR_HEIGHT, winX + winW - 1f, winY + TOP_BAR_HEIGHT, 1f, theme.border());

        if (activeTab.isModuleTab() && selectedModule != null) {

            float bx = topX + CONTENT_PADDING;
            float by = winY + 12f;
            float bw = 66f;
            float bh = 30f;
            backButtonRect = new HitRect(bx, by, bw, bh);
            boolean backHover = backButtonRect.contains(mouseX, mouseY);
            ui.drawRoundedRect(bx, by, bw, bh, 4f, backHover ? theme.surfaceElevated() : theme.surface());
            ui.drawRoundedRectOutline(bx, by, bw, bh, 4f, 1f, backHover ? theme.borderHover() : theme.border());
            ui.drawText(FontManager.INTER_MEDIUM, 11.5f, bx + bw * 0.5f, by + bh * 0.5f, "<- Back",
                    theme.textPrimary(), UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);

            ui.drawText(FontManager.INTER_SEMIBOLD, 15f, bx + bw + 14f, winY + TOP_BAR_HEIGHT * 0.5f,
                    selectedModule.getName(), theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

            float rw = 74f;
            float rx = winX + winW - CONTENT_PADDING - rw;
            resetButtonRect = new HitRect(rx, by, rw, bh);
            boolean resetHover = resetButtonRect.contains(mouseX, mouseY);
            ui.drawRoundedRect(rx, by, rw, bh, 4f, resetHover ? theme.danger() : withAlpha(theme.danger(), 0.14f));
            ui.drawRoundedRectOutline(rx, by, rw, bh, 4f, 1f, theme.danger());
            ui.drawText(FontManager.INTER_MEDIUM, 11.5f, rx + rw * 0.5f, by + bh * 0.5f, "Reset",
                    resetHover ? theme.textPrimary() : theme.danger(), UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
            if (resetHover) {
                pendingTooltip = "Reset all settings for " + selectedModule.getName() + " to defaults";
            }
            searchBarRect = new HitRect(0, 0, 0, 0);
            searchClearRect = new HitRect(0, 0, 0, 0);
            return;
        }

        backButtonRect = new HitRect(0, 0, 0, 0);
        resetButtonRect = new HitRect(0, 0, 0, 0);

        String title = activeTab.getLabel();
        ui.drawText(FontManager.INTER_SEMIBOLD, 15f, topX + CONTENT_PADDING, winY + TOP_BAR_HEIGHT * 0.5f,
                title, theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        if (activeTab.isModuleTab()) {
            float searchW = Math.min(240f, topW * 0.42f);
            float searchH = 30f;
            float searchX = winX + winW - CONTENT_PADDING - searchW;
            float searchY = winY + (TOP_BAR_HEIGHT - searchH) * 0.5f;
            searchBarRect = new HitRect(searchX, searchY, searchW, searchH);

            searchFocusAnim.setTarget(searchFocused ? 1f : 0f);
            float focusT = searchFocusAnim.update(dt);
            boolean hovered = searchBarRect.contains(mouseX, mouseY);
            int borderColor = AnimationUtil.lerpColor(hovered ? theme.borderHover() : theme.border(), theme.accent(), focusT);

            ui.drawRoundedRect(searchX, searchY, searchW, searchH, 4f, theme.surfacePressed());
            ui.drawRoundedRectOutline(searchX, searchY, searchW, searchH, 4f, 1f, borderColor);

            String displayText = searchQuery.isEmpty() ? "Search modules..." : searchQuery;
            int textColor = searchQuery.isEmpty() ? theme.textMuted() : theme.textPrimary();
            if (searchFocused && ((System.currentTimeMillis() / 500L) % 2L == 0L)) {
                displayText = searchQuery + "|";
                textColor = theme.textPrimary();
            }

            ui.pushScissor(searchX + 8f, searchY, searchW - 28f, searchH);
            ui.drawText(FontManager.INTER_REGULAR, 12f, searchX + 10f, searchY + searchH * 0.5f,
                    displayText, textColor, UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
            ui.popScissor();

            if (!searchQuery.isEmpty()) {
                float cx = searchX + searchW - 22f;
                searchClearRect = new HitRect(cx, searchY, 20f, searchH);
                boolean clearHover = searchClearRect.contains(mouseX, mouseY);
                ui.drawText(FontManager.INTER_MEDIUM, 13f, cx + 10f, searchY + searchH * 0.5f, "x",
                        clearHover ? theme.textPrimary() : theme.textSecondary(),
                        UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
            } else {
                searchClearRect = new HitRect(0, 0, 0, 0);
            }
        } else {
            searchBarRect = new HitRect(0, 0, 0, 0);
            searchClearRect = new HitRect(0, 0, 0, 0);
        }
    }

    private void renderContent(UiRenderer ui, double mouseX, double mouseY, float dt, Theme.ThemePreset theme) {
        float vx = winX + SIDEBAR_WIDTH + 1f;
        float vy = winY + TOP_BAR_HEIGHT + 1f;
        float vw = winW - SIDEBAR_WIDTH - 2f;
        float vh = winH - TOP_BAR_HEIGHT - 2f;
        contentViewportRect = new HitRect(vx, vy, vw, vh);

        ui.pushScissor(vx, vy, vw, vh);
        try {
            if (activeTab.isModuleTab()) {
                if (selectedModule != null) {
                    renderModuleDetail(ui, vx, vy, vw, vh, mouseX, mouseY, dt, theme);
                } else {
                    renderModuleGrid(ui, vx, vy, vw, vh, mouseX, mouseY, dt, theme);
                }
            } else if (activeTab == SidebarTab.APPEARANCE) {
                renderAppearanceTab(ui, vx, vy, vw, vh, mouseX, mouseY, theme);
            } else if (activeTab == SidebarTab.PROFILES) {
                renderProfilesTab(ui, vx, vy, vw, vh, mouseX, mouseY, dt, theme);
            } else if (activeTab == SidebarTab.SETTINGS) {
                renderSettingsTab(ui, vx, vy, vw, vh, mouseX, mouseY, theme);
            }
        } finally {
            ui.popScissor();
        }
    }

    private void renderModuleGrid(UiRenderer ui, float vx, float vy, float vw, float vh,
                                  double mouseX, double mouseY, float dt, Theme.ThemePreset theme) {
        float innerX = vx + CONTENT_PADDING;
        float innerW = vw - CONTENT_PADDING * 2f;
        int cols = innerW >= 620f ? 3 : 2;
        float cardW = (innerW - CARD_GAP * (cols - 1)) / cols;

        int count = moduleCards.size();
        if (count == 0) {
            ui.drawText(FontManager.INTER_REGULAR, 13f, vx + vw * 0.5f, vy + vh * 0.45f,
                    searchQuery.isEmpty() ? "No modules registered in this category." : "No modules match \"" + searchQuery + "\"",
                    theme.textMuted(), UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
            return;
        }

        int rows = (count + cols - 1) / cols;
        float totalH = CONTENT_PADDING * 2f + rows * CARD_HEIGHT + Math.max(0, rows - 1) * CARD_GAP;
        gridScroller.setMaxScroll(Math.max(0f, totalH - vh));
        gridScroller.update(dt);
        float scrollY = gridScroller.getOffset();

        for (int i = 0; i < count; i++) {
            int col = i % cols;
            int row = i / cols;
            float cx = innerX + col * (cardW + CARD_GAP);
            float cy = vy + CONTENT_PADDING + row * (CARD_HEIGHT + CARD_GAP) - scrollY;

            ModuleCardWidget card = moduleCards.get(i);
            card.setBounds(cx, cy, cardW, CARD_HEIGHT);
            if (cy + CARD_HEIGHT >= vy && cy <= vy + vh) {
                card.render(ui, mouseX, mouseY, dt);
                if (card.isHovered() && card.getTooltip() != null && !card.getTooltip().isEmpty()) {
                    pendingTooltip = card.getTooltip();
                }
            }
        }

        renderScrollbar(ui, vx + vw - 6f, vy + 8f, vh - 16f, gridScroller, totalH, vh, theme);
    }

    private void renderModuleDetail(UiRenderer ui, float vx, float vy, float vw, float vh,
                                    double mouseX, double mouseY, float dt, Theme.ThemePreset theme) {
        float innerX = vx + CONTENT_PADDING;
        float innerW = vw - CONTENT_PADDING * 2f;

        float scrollY = detailScroller.getOffset();
        float cursorY = vy + CONTENT_PADDING - scrollY;

        float headerH = 72f;
        ui.drawRoundedRect(innerX, cursorY, innerW, headerH, 6f, theme.surface());
        ui.drawRoundedRectOutline(innerX, cursorY, innerW, headerH, 6f, 1f, theme.border());

        ui.drawText(FontManager.INTER_MEDIUM, 13f, innerX + 14f, cursorY + 22f,
                selectedModule.getName(), theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        ui.drawText(FontManager.INTER_REGULAR, 11f, innerX + 14f, cursorY + 44f,
                selectedModule.getDescription(), theme.textSecondary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        if (moduleDetailToggle != null) {
            moduleDetailToggle.setPosition(innerX + innerW - 14f - ToggleWidget.DEFAULT_WIDTH, cursorY + 13f);
            moduleDetailToggle.render(ui, mouseX, mouseY, dt);
        }
        if (moduleDetailKeybind != null) {
            moduleDetailKeybind.setBounds(innerX + innerW - 14f - 110f, cursorY + 40f, 110f, 22f);
            moduleDetailKeybind.render(ui, mouseX, mouseY, dt);
        }

        cursorY += headerH + 14f;

        for (int i = 0; i < settingRows.size(); i++) {
            SettingRow row = settingRows.get(i);
            FoxzeringWidget widget = row.widget();
            float widgetW = Math.min(220f, innerW * 0.44f);
            if (widget instanceof ToggleWidget) {
                widgetW = ToggleWidget.DEFAULT_WIDTH;
            }
            float rowH = Math.max(46f, widget.getHeight() + 20f);

            ui.drawRoundedRect(innerX, cursorY, innerW, rowH, 6f, theme.surface());
            ui.drawRoundedRectOutline(innerX, cursorY, innerW, rowH, 6f, 1f, theme.border());

            ui.drawText(FontManager.INTER_MEDIUM, 12.5f, innerX + 14f, cursorY + 16f,
                    row.setting().getName(), theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
            String desc = row.setting().getDescription();
            if (!desc.isEmpty()) {
                ui.drawText(FontManager.INTER_REGULAR, 10.5f, innerX + 14f, cursorY + 32f,
                        desc, theme.textSecondary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
            }

            float wx = innerX + innerW - 14f - widgetW;
            float wy = cursorY + 10f;
            if (widget instanceof ToggleWidget) {
                widget.setPosition(wx, cursorY + (rowH - widget.getHeight()) * 0.5f);
            } else if (widget instanceof ColorPickerWidget) {
                widget.setPosition(wx, wy);
                widget.setSize(widgetW, widget.getHeight());
            } else {
                widget.setBounds(wx, cursorY + (rowH - 24f) * 0.5f, widgetW, 24f);
            }
            widget.render(ui, mouseX, mouseY, dt);
            if (widget.isHovered() && widget.getTooltip() != null && !widget.getTooltip().isEmpty()) {
                pendingTooltip = widget.getTooltip();
            }

            cursorY += rowH + 8f;
        }

        float totalH = (cursorY + scrollY) - vy + CONTENT_PADDING;
        detailScroller.setMaxScroll(Math.max(0f, totalH - vh));
        detailScroller.update(dt);

        renderScrollbar(ui, vx + vw - 6f, vy + 8f, vh - 16f, detailScroller, totalH, vh, theme);
    }

    private void renderAppearanceTab(UiRenderer ui, float vx, float vy, float vw, float vh,
                                     double mouseX, double mouseY, Theme.ThemePreset theme) {
        themeCardRects.clear();
        float innerX = vx + CONTENT_PADDING;
        float innerW = vw - CONTENT_PADDING * 2f;
        float y = vy + CONTENT_PADDING;

        ui.drawText(FontManager.INTER_MEDIUM, 13f, innerX, y + 6f, "Theme Presets",
                theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        ui.drawText(FontManager.INTER_REGULAR, 11f, innerX, y + 24f,
                "Switch flat color tokens live across the entire client UI.",
                theme.textSecondary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        y += 42f;

        List<Theme.ThemePreset> presets = Theme.getPresets();
        float cardH = 74f;
        for (int i = 0; i < presets.size(); i++) {
            Theme.ThemePreset preset = presets.get(i);
            HitRect rect = new HitRect(innerX, y, innerW, cardH);
            themeCardRects.add(rect);

            boolean active = preset.id().equals(theme.id());
            boolean hovered = rect.contains(mouseX, mouseY);

            ui.drawRoundedRect(innerX, y, innerW, cardH, 6f,
                    hovered ? theme.surfaceElevated() : theme.surface());
            ui.drawRoundedRectOutline(innerX, y, innerW, cardH, 6f, 1f,
                    active ? theme.accent() : (hovered ? theme.borderHover() : theme.border()));

            ui.drawText(FontManager.INTER_SEMIBOLD, 13.5f, innerX + 14f, y + 24f,
                    preset.name(), theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
            ui.drawText(FontManager.MONO_REGULAR, 10.5f, innerX + 14f, y + 46f,
                    "id: " + preset.id(), theme.textSecondary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

            int[] swatches = {preset.canvas(), preset.surface(), preset.border(), preset.accent(), preset.textPrimary()};
            float sx = innerX + innerW - 14f - swatches.length * 22f;
            float sy = y + (cardH - 16f) * 0.5f;
            for (int c = 0; c < swatches.length; c++) {
                ui.drawRoundedRect(sx + c * 22f, sy, 16f, 16f, 3f, swatches[c]);
                ui.drawRoundedRectOutline(sx + c * 22f, sy, 16f, 16f, 3f, 1f, theme.border());
            }

            if (active) {
                float badgeW = 54f;
                float bx = sx - badgeW - 14f;
                float by = y + (cardH - 22f) * 0.5f;
                ui.drawRoundedRect(bx, by, badgeW, 22f, 4f, theme.accentSubtle());
                ui.drawText(FontManager.INTER_MEDIUM, 10.5f, bx + badgeW * 0.5f, by + 11f, "ACTIVE",
                        theme.accent(), UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
            }

            y += cardH + 10f;
        }
    }

    private void renderProfilesTab(UiRenderer ui, float vx, float vy, float vw, float vh,
                                   double mouseX, double mouseY, float dt, Theme.ThemePreset theme) {
        profileSwitchRects.clear();
        profileDeleteRects.clear();

        ConfigManager config = FoxzeringClient.getConfigManager();
        float innerX = vx + CONTENT_PADDING;
        float innerW = vw - CONTENT_PADDING * 2f;
        float topY = vy + CONTENT_PADDING;

        float inputW = Math.min(200f, innerW * 0.34f);
        newProfileInputRect = new HitRect(innerX, topY, inputW, 30f);
        boolean inputHover = newProfileInputRect.contains(mouseX, mouseY);
        ui.drawRoundedRect(innerX, topY, inputW, 30f, 4f, theme.surfacePressed());
        ui.drawRoundedRectOutline(innerX, topY, inputW, 30f, 4f, 1f,
                newProfileFocused ? theme.accent() : (inputHover ? theme.borderHover() : theme.border()));

        String inputDisplay = newProfileName.isEmpty() ? "New profile name..." : newProfileName;
        int inputColor = newProfileName.isEmpty() ? theme.textMuted() : theme.textPrimary();
        if (newProfileFocused && ((System.currentTimeMillis() / 500L) % 2L == 0L)) {
            inputDisplay = newProfileName + "|";
            inputColor = theme.textPrimary();
        }
        ui.drawText(FontManager.INTER_REGULAR, 11.5f, innerX + 10f, topY + 15f, inputDisplay,
                inputColor, UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        float createX = innerX + inputW + 8f;
        createProfileBtnRect = new HitRect(createX, topY, 72f, 30f);
        drawFlatButton(ui, createProfileBtnRect, "Create", mouseX, mouseY, theme, true);

        float importW = 104f;
        float exportW = 104f;
        importBase64BtnRect = new HitRect(innerX + innerW - importW, topY, importW, 30f);
        exportBase64BtnRect = new HitRect(innerX + innerW - importW - exportW - 8f, topY, exportW, 30f);
        drawFlatButton(ui, exportBase64BtnRect, "Export B64", mouseX, mouseY, theme, false);
        drawFlatButton(ui, importBase64BtnRect, "Import B64", mouseX, mouseY, theme, false);

        if (statusBannerTimer > 0f && !statusBanner.isEmpty()) {
            ui.drawText(FontManager.INTER_MEDIUM, 11f, innerX, topY + 42f, statusBanner,
                    theme.accent(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        }

        float listTop = topY + 54f;
        float listH = vh - (listTop - vy);
        List<String> profiles = config != null ? config.listProfiles() : List.of(ConfigManager.DEFAULT_PROFILE);
        String activeProfile = config != null ? config.getActiveProfile() : ConfigManager.DEFAULT_PROFILE;

        float rowH = 48f;
        float rowGap = 8f;
        float totalH = profiles.size() * (rowH + rowGap) + CONTENT_PADDING;
        profileScroller.setMaxScroll(Math.max(0f, totalH - listH));
        profileScroller.update(dt);
        float scrollY = profileScroller.getOffset();

        ui.pushScissor(vx, listTop, vw, listH);
        for (int i = 0; i < profiles.size(); i++) {
            String name = profiles.get(i);
            float ry = listTop + i * (rowH + rowGap) - scrollY;
            boolean isActive = name.equals(activeProfile);
            HitRect rowRect = new HitRect(innerX, ry, innerW, rowH);
            boolean hovered = rowRect.contains(mouseX, mouseY);

            ui.drawRoundedRect(innerX, ry, innerW, rowH, 6f, hovered ? theme.surfaceElevated() : theme.surface());
            ui.drawRoundedRectOutline(innerX, ry, innerW, rowH, 6f, 1f,
                    isActive ? theme.accent() : (hovered ? theme.borderHover() : theme.border()));

            ui.drawText(FontManager.MONO_MEDIUM, 12.5f, innerX + 14f, ry + rowH * 0.5f,
                    name, theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

            float rightX = innerX + innerW - 12f;
            if (!ConfigManager.DEFAULT_PROFILE.equals(name)) {
                HitRect delRect = new HitRect(rightX - 62f, ry + 10f, 62f, 28f);
                profileDeleteRects.add(delRect);
                boolean delHover = delRect.contains(mouseX, mouseY);
                ui.drawRoundedRect(delRect.x(), delRect.y(), delRect.w(), delRect.h(), 4f,
                        delHover ? theme.danger() : withAlpha(theme.danger(), 0.14f));
                ui.drawRoundedRectOutline(delRect.x(), delRect.y(), delRect.w(), delRect.h(), 4f, 1f, theme.danger());
                ui.drawText(FontManager.INTER_MEDIUM, 11f, delRect.x() + delRect.w() * 0.5f, delRect.y() + 14f,
                        "Delete", delHover ? theme.textPrimary() : theme.danger(),
                        UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
                rightX -= 70f;
            } else {
                profileDeleteRects.add(new HitRect(0, 0, 0, 0));
            }

            if (isActive) {
                profileSwitchRects.add(new HitRect(0, 0, 0, 0));
                float bx = rightX - 64f;
                ui.drawRoundedRect(bx, ry + 12f, 64f, 24f, 4f, theme.accentSubtle());
                ui.drawText(FontManager.INTER_MEDIUM, 10.5f, bx + 32f, ry + 24f, "ACTIVE",
                        theme.accent(), UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
            } else {
                HitRect swRect = new HitRect(rightX - 68f, ry + 10f, 68f, 28f);
                profileSwitchRects.add(swRect);
                drawFlatButton(ui, swRect, "Switch", mouseX, mouseY, theme, false);
            }
        }
        ui.popScissor();
    }

    private void renderSettingsTab(UiRenderer ui, float vx, float vy, float vw, float vh,
                                   double mouseX, double mouseY, Theme.ThemePreset theme) {
        float innerX = vx + CONTENT_PADDING;
        float innerW = vw - CONTENT_PADDING * 2f;
        float y = vy + CONTENT_PADDING;

        ConfigManager config = FoxzeringClient.getConfigManager();
        ModuleManager manager = FoxzeringClient.getModuleManager();

        float infoH = 128f;
        ui.drawRoundedRect(innerX, y, innerW, infoH, 6f, theme.surface());
        ui.drawRoundedRectOutline(innerX, y, innerW, infoH, 6f, 1f, theme.border());

        ui.drawText(FontManager.INTER_SEMIBOLD, 14f, innerX + 16f, y + 24f, "Foxzering Client",
                theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        ui.drawText(FontManager.MONO_REGULAR, 11.5f, innerX + 16f, y + 48f,
                "Minecraft 1.21.11  |  Fabric Loader  |  LWJGL NanoVG",
                theme.textSecondary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        ui.drawText(FontManager.MONO_REGULAR, 11.5f, innerX + 16f, y + 70f,
                "Modules: " + (manager != null ? manager.getAll().size() : 0)
                        + "  |  Active Profile: " + (config != null ? config.getActiveProfile() : "default")
                        + "  |  Theme: " + theme.name(),
                theme.textSecondary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        ui.drawText(FontManager.MONO_REGULAR, 10.5f, innerX + 16f, y + 96f,
                "Config Dir: " + (config != null ? config.getBaseDir().toString() : "config/foxzering-client"),
                theme.textMuted(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        y += infoH + 16f;

        saveNowBtnRect = new HitRect(innerX, y, 130f, 34f);
        openFolderBtnRect = new HitRect(innerX + 142f, y, 160f, 34f);
        drawFlatButton(ui, saveNowBtnRect, "Save Config Now", mouseX, mouseY, theme, true);
        drawFlatButton(ui, openFolderBtnRect, "Open Config Folder", mouseX, mouseY, theme, false);

        y += 44f;
        openScreenshotsBtnRect = new HitRect(innerX, y, 196f, 34f);
        drawFlatButton(ui, openScreenshotsBtnRect, "Open Screenshot Manager", mouseX, mouseY, theme, false);

        if (statusBannerTimer > 0f && !statusBanner.isEmpty()) {
            ui.drawText(FontManager.INTER_MEDIUM, 11.5f, innerX, y + 52f, statusBanner,
                    theme.accent(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        }
    }

    private void drawFlatButton(UiRenderer ui, HitRect rect, String label,
                                double mouseX, double mouseY, Theme.ThemePreset theme, boolean accent) {
        boolean hovered = rect.contains(mouseX, mouseY);
        int bg = accent
                ? (hovered ? theme.accentHover() : theme.accent())
                : (hovered ? theme.surfaceElevated() : theme.surface());
        int border = accent ? bg : (hovered ? theme.borderHover() : theme.border());
        int text = accent ? theme.canvas() : theme.textPrimary();

        ui.drawRoundedRect(rect.x(), rect.y(), rect.w(), rect.h(), 4f, bg);
        if (!accent) {
            ui.drawRoundedRectOutline(rect.x(), rect.y(), rect.w(), rect.h(), 4f, 1f, border);
        }
        ui.drawText(FontManager.INTER_MEDIUM, 11.5f, rect.x() + rect.w() * 0.5f, rect.y() + rect.h() * 0.5f,
                label, text, UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
    }

    private void renderScrollbar(UiRenderer ui, float x, float y, float trackH,
                                 AnimationUtil.KineticScroller scroller, float totalH, float viewH,
                                 Theme.ThemePreset theme) {
        if (totalH <= viewH || scroller.getMaxScroll() <= 0f) {
            return;
        }
        float thumbH = Math.max(24f, trackH * (viewH / totalH));
        float progress = scroller.getOffset() / scroller.getMaxScroll();
        float thumbY = y + progress * (trackH - thumbH);
        ui.drawRoundedRect(x, thumbY, 3f, thumbH, 1.5f, theme.borderHover());
    }

    private void renderTooltip(UiRenderer ui, double mouseX, double mouseY, String text, Theme.ThemePreset theme) {
        float padX = 10f;
        float h = 26f;
        float w = ui.measureText(FontManager.INTER_REGULAR, 11f, text) + padX * 2f;
        float tx = (float) mouseX + 12f;
        float ty = (float) mouseY + 14f;
        if (tx + w > logicalWidth - 8f) {
            tx = logicalWidth - w - 8f;
        }
        if (ty + h > logicalHeight - 8f) {
            ty = (float) mouseY - h - 8f;
        }
        ui.drawRoundedRect(tx, ty, w, h, 4f, theme.surfaceElevated());
        ui.drawRoundedRectOutline(tx, ty, w, h, 4f, 1f, theme.border());
        ui.drawText(FontManager.INTER_REGULAR, 11f, tx + padX, ty + h * 0.5f, text,
                theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = toUiMouseX(event.x());
        double my = toUiMouseY(event.y());
        int button = event.button();

        SidebarTab[] tabs = SidebarTab.values();
        for (int i = 0; i < tabs.length; i++) {
            if (sidebarRects[i] != null && sidebarRects[i].contains(mx, my)) {
                if (activeTab != tabs[i] || selectedModule != null) {
                    activeTab = tabs[i];
                    selectedModule = null;
                    searchFocused = false;
                    newProfileFocused = false;
                    gridScroller.reset();
                    rebuildModuleCards();
                }
                return true;
            }
        }

        if (backButtonRect.contains(mx, my)) {
            selectedModule = null;
            detailScroller.reset();
            return true;
        }
        if (resetButtonRect.contains(mx, my) && selectedModule != null) {
            for (Setting<?> setting : selectedModule.getSettings()) {
                setting.reset();
            }
            rebuildModuleDetailWidgets();
            markDirtyAndSave();
            return true;
        }
        if (searchClearRect.contains(mx, my)) {
            searchQuery = "";
            searchFocused = true;
            rebuildModuleCards();
            return true;
        }
        if (searchBarRect.contains(mx, my)) {
            searchFocused = true;
            newProfileFocused = false;
            return true;
        }
        searchFocused = false;

        if (activeTab.isModuleTab() && contentViewportRect.contains(mx, my)) {
            if (selectedModule != null) {
                boolean handled = false;
                if (moduleDetailToggle != null && moduleDetailToggle.mouseClicked(mx, my, button)) {
                    handled = true;
                } else if (moduleDetailKeybind != null && moduleDetailKeybind.mouseClicked(mx, my, button)) {
                    handled = true;
                } else {
                    for (int i = 0; i < settingRows.size(); i++) {
                        if (settingRows.get(i).widget().mouseClicked(mx, my, button)) {
                            handled = true;
                            break;
                        }
                    }
                }
                if (handled) {
                    markDirtyAndSave();
                    return true;
                }
            } else {
                for (int i = 0; i < moduleCards.size(); i++) {
                    if (moduleCards.get(i).mouseClicked(mx, my, button)) {
                        markDirtyAndSave();
                        return true;
                    }
                }
            }
        } else if (activeTab == SidebarTab.APPEARANCE) {
            List<Theme.ThemePreset> presets = Theme.getPresets();
            for (int i = 0; i < Math.min(themeCardRects.size(), presets.size()); i++) {
                if (themeCardRects.get(i).contains(mx, my)) {
                    Theme.setActive(presets.get(i));
                    markDirtyAndSave();
                    return true;
                }
            }
        } else if (activeTab == SidebarTab.PROFILES) {
            if (handleProfilesClick(mx, my)) {
                return true;
            }
        } else if (activeTab == SidebarTab.SETTINGS) {
            if (saveNowBtnRect.contains(mx, my)) {
                saveIfNeeded(true);
                setStatusBanner("Configuration saved.");
                return true;
            }
            if (openFolderBtnRect.contains(mx, my)) {
                ConfigManager config = FoxzeringClient.getConfigManager();
                if (config != null) {
                    Util.getPlatform().openFile(config.getBaseDir().toFile());
                }
                return true;
            }
            if (openScreenshotsBtnRect.contains(mx, my)) {
                Minecraft.getInstance().gui.setScreen(new ScreenshotManagerScreen(this));
                return true;
            }
        }

        newProfileFocused = false;
        return super.mouseClicked(event, doubleClick);
    }

    private boolean handleProfilesClick(double mx, double my) {
        if (newProfileInputRect.contains(mx, my)) {
            newProfileFocused = true;
            return true;
        }
        newProfileFocused = false;

        ConfigManager config = FoxzeringClient.getConfigManager();
        if (config == null) {
            return false;
        }

        if (createProfileBtnRect.contains(mx, my)) {
            createNewProfile(config);
            return true;
        }
        if (exportBase64BtnRect.contains(mx, my)) {
            Minecraft.getInstance().keyboardHandler.setClipboard(config.exportToBase64());
            setStatusBanner("Exported Base64 profile to clipboard.");
            return true;
        }
        if (importBase64BtnRect.contains(mx, my)) {
            String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
            if (config.importFromBase64(clip)) {
                rebuildModuleCards();
                setStatusBanner("Imported Base64 profile from clipboard.");
            } else {
                setStatusBanner("Clipboard does not contain valid Base64 config.");
            }
            return true;
        }

        List<String> profiles = config.listProfiles();
        for (int i = 0; i < Math.min(profiles.size(), profileSwitchRects.size()); i++) {
            if (profileSwitchRects.get(i).contains(mx, my)) {
                config.switchProfile(profiles.get(i));
                rebuildModuleCards();
                setStatusBanner("Switched to profile '" + profiles.get(i) + "'.");
                return true;
            }
            if (i < profileDeleteRects.size() && profileDeleteRects.get(i).contains(mx, my)) {
                String name = profiles.get(i);
                if (config.deleteProfile(name)) {
                    rebuildModuleCards();
                    setStatusBanner("Deleted profile '" + name + "'.");
                }
                return true;
            }
        }
        return false;
    }

    private void createNewProfile(ConfigManager config) {
        String trimmed = newProfileName.trim();
        if (trimmed.isEmpty()) {
            setStatusBanner("Enter a profile name first.");
            return;
        }
        config.saveProfile(trimmed);
        config.switchProfile(trimmed);
        newProfileName = "";
        newProfileFocused = false;
        rebuildModuleCards();
        setStatusBanner("Created & switched to '" + trimmed + "'.");
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        double mx = toUiMouseX(event.x());
        double my = toUiMouseY(event.y());
        int button = event.button();

        if (activeTab.isModuleTab() && selectedModule != null) {
            for (int i = 0; i < settingRows.size(); i++) {
                if (settingRows.get(i).widget().mouseReleased(mx, my, button)) {
                    markDirtyAndSave();
                }
            }
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        double mx = toUiMouseX(event.x());
        double my = toUiMouseY(event.y());
        int button = event.button();

        if (activeTab.isModuleTab() && selectedModule != null) {
            for (int i = 0; i < settingRows.size(); i++) {
                if (settingRows.get(i).widget().mouseDragged(mx, my, button, deltaX, deltaY)) {
                    dirtyConfig = true;
                    return true;
                }
            }
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double mx = toUiMouseX(mouseX);
        double my = toUiMouseY(mouseY);
        if (contentViewportRect.contains(mx, my)) {
            if (activeTab.isModuleTab()) {
                if (selectedModule != null) {
                    detailScroller.onWheel(scrollY);
                } else {
                    gridScroller.onWheel(scrollY);
                }
                return true;
            } else if (activeTab == SidebarTab.PROFILES) {
                profileScroller.onWheel(scrollY);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        int scanCode = event.scancode();
        int modifiers = event.modifiers();

        if (activeTab.isModuleTab() && selectedModule != null) {
            if (moduleDetailKeybind != null && moduleDetailKeybind.keyPressed(keyCode, scanCode, modifiers)) {
                markDirtyAndSave();
                return true;
            }
            for (int i = 0; i < settingRows.size(); i++) {
                if (settingRows.get(i).widget().keyPressed(keyCode, scanCode, modifiers)) {
                    markDirtyAndSave();
                    return true;
                }
            }
        }

        if (searchFocused) {
            if (keyCode == Keys.KEY_BACKSPACE && !searchQuery.isEmpty()) {
                searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                rebuildModuleCards();
                return true;
            }
            if (keyCode == Keys.KEY_ESCAPE) {
                if (!searchQuery.isEmpty()) {
                    searchQuery = "";
                    rebuildModuleCards();
                } else {
                    searchFocused = false;
                }
                return true;
            }
            if (keyCode == Keys.KEY_ENTER || keyCode == Keys.KEY_KP_ENTER) {
                searchFocused = false;
                return true;
            }
            return true;
        }

        if (newProfileFocused) {
            if (keyCode == Keys.KEY_BACKSPACE && !newProfileName.isEmpty()) {
                newProfileName = newProfileName.substring(0, newProfileName.length() - 1);
                return true;
            }
            if (keyCode == Keys.KEY_ENTER || keyCode == Keys.KEY_KP_ENTER) {
                ConfigManager config = FoxzeringClient.getConfigManager();
                if (config != null) {
                    createNewProfile(config);
                }
                return true;
            }
            if (keyCode == Keys.KEY_ESCAPE) {
                newProfileFocused = false;
                return true;
            }
            return true;
        }

        if (keyCode == Keys.KEY_ESCAPE) {
            if (selectedModule != null) {
                selectedModule = null;
                detailScroller.reset();
            } else {
                beginClose();
            }
            return true;
        }

        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (!event.isAllowedChatCharacter()) {
            return super.charTyped(event);
        }
        char ch = (char) event.codepoint();
        int modifiers = event.modifiers();

        if (activeTab.isModuleTab() && selectedModule != null) {
            for (int i = 0; i < settingRows.size(); i++) {
                if (settingRows.get(i).widget().charTyped(ch, modifiers)) {
                    markDirtyAndSave();
                    return true;
                }
            }
        }

        if (searchFocused) {
            if (searchQuery.length() < 48) {
                searchQuery += ch;
                rebuildModuleCards();
            }
            return true;
        }

        if (newProfileFocused) {
            String s = String.valueOf(ch);
            if (newProfileName.length() < 48 && SAFE_PROFILE_CHAR.matcher(s).matches()) {
                newProfileName += ch;
            }
            return true;
        }

        return super.charTyped(event);
    }

    private void rebuildModuleCards() {
        moduleCards.clear();
        ModuleManager manager = FoxzeringClient.getModuleManager();
        if (manager == null) {
            return;
        }

        List<Module> candidates = new ArrayList<>();
        if (activeTab == SidebarTab.ALL_MODULES) {
            candidates.addAll(manager.getAll());
        } else if (activeTab.getCategory() != null) {
            candidates.addAll(manager.getByCategory(activeTab.getCategory()));
        }

        String query = searchQuery.trim().toLowerCase(Locale.ROOT);
        if (!query.isEmpty()) {
            record ScoredModule(Module module, int score) {
            }
            List<ScoredModule> scored = new ArrayList<>();
            for (Module mod : candidates) {
                int nameScore = fuzzyScore(mod.getName(), query);
                int descScore = fuzzyScore(mod.getDescription(), query);
                int best = Math.max(nameScore, descScore > 0 ? descScore - 20 : -1);
                if (best >= 0) {
                    scored.add(new ScoredModule(mod, best));
                }
            }
            scored.sort(Comparator.comparingInt(ScoredModule::score).reversed());
            for (ScoredModule sm : scored) {
                moduleCards.add(new ModuleCardWidget(0f, 0f, 200f, CARD_HEIGHT, sm.module(), this::openModuleSettings));
            }
        } else {
            for (Module mod : candidates) {
                moduleCards.add(new ModuleCardWidget(0f, 0f, 200f, CARD_HEIGHT, mod, this::openModuleSettings));
            }
        }
        gridScroller.reset();
    }

    private void openModuleSettings(Module module) {
        this.selectedModule = module;
        detailScroller.reset();
        rebuildModuleDetailWidgets();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void rebuildModuleDetailWidgets() {
        settingRows.clear();
        moduleDetailToggle = null;
        moduleDetailKeybind = null;
        if (selectedModule == null) {
            return;
        }

        moduleDetailToggle = new ToggleWidget(0f, 0f,
                selectedModule::isEnabled,
                enabled -> {
                    selectedModule.setEnabled(enabled);
                    markDirtyAndSave();
                },
                "Toggle " + selectedModule.getName());
        moduleDetailKeybind = new KeybindWidget(0f, 0f, 110f, 22f, selectedModule);

        for (Setting<?> setting : selectedModule.getSettings()) {
            FoxzeringWidget widget = null;
            if (setting instanceof Setting.BoolSetting boolSetting) {
                widget = new ToggleWidget(0f, 0f, boolSetting);
            } else if (setting instanceof Setting.IntSetting intSetting) {
                widget = new SliderWidget(0f, 0f, 200f, 24f, intSetting);
            } else if (setting instanceof Setting.DoubleSetting doubleSetting) {
                widget = new SliderWidget(0f, 0f, 200f, 24f, doubleSetting);
            } else if (setting instanceof Setting.ColorSetting colorSetting) {
                widget = new ColorPickerWidget(0f, 0f, 200f, colorSetting);
            } else if (setting instanceof Setting.KeybindSetting keybindSetting) {
                widget = new KeybindWidget(0f, 0f, 140f, 24f, keybindSetting);
            } else if (setting instanceof Setting.EnumSetting enumSetting) {
                widget = new EnumCycleWidget(0f, 0f, 180f, 24f, enumSetting);
            }

            if (widget != null) {
                settingRows.add(new SettingRow(setting, widget));
            }
        }
    }

    private void setStatusBanner(String message) {
        this.statusBanner = message;
        this.statusBannerTimer = 3.5f;
    }

    private static int fuzzyScore(String text, String query) {
        if (text == null || text.isEmpty()) {
            return -1;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        int idx = lower.indexOf(query);
        if (idx == 0) {
            return 1000 - lower.length();
        }
        if (idx > 0) {
            return 700 - idx * 4;
        }
        int qi = 0;
        int consecutive = 0;
        int score = 0;
        for (int ti = 0; ti < lower.length() && qi < query.length(); ti++) {
            if (lower.charAt(ti) == query.charAt(qi)) {
                qi++;
                consecutive++;
                score += 15 + consecutive * 10;
            } else {
                consecutive = 0;
            }
        }
        return qi == query.length() ? score : -1;
    }

    private static int withAlpha(int argb, float alpha01) {
        int a = Math.round(AnimationUtil.clamp(alpha01, 0f, 1f) * ((argb >>> 24) & 0xFF));
        return (a << 24) | (argb & 0x00FFFFFF);
    }
}
