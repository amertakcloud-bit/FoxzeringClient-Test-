package com.foxzering.ui.screen;

import com.mojang.blaze3d.platform.Window;
import com.mojang.realmsclient.RealmsMainScreen;
import com.foxzering.FoxzeringClient;
import com.foxzering.ui.render.AnimationUtil;
import com.foxzering.ui.render.FontManager;
import com.foxzering.ui.render.UiRenderer;
import com.foxzering.ui.theme.Theme;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

public class FoxzeringTitleScreen extends Screen {

    private record HitRect(float x, float y, float w, float h) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private static final class MenuButton {
        final String label;
        final boolean danger;
        final Runnable action;
        final AnimationUtil.SmoothValue hoverAnim = new AnimationUtil.SmoothValue(0f, 120f);
        HitRect rect = new HitRect(0, 0, 0, 0);

        MenuButton(String label, boolean danger, Runnable action) {
            this.label = label;
            this.danger = danger;
            this.action = action;
        }
    }

    private static final int DEFAULT_CANVAS = 0xFF101510;

    private final AnimationUtil.FrameTimer frameTimer = new AnimationUtil.FrameTimer();
    private final AnimationUtil.SmoothValue introAnim = new AnimationUtil.SmoothValue(0f, 220f);

    private final List<MenuButton> primaryButtons = new ArrayList<>();
    private final List<MenuButton> secondaryButtons = new ArrayList<>();

    // Put your own links here.
    private static final String TIKTOK_URL = "https://www.tiktok.com/";
    private static final String TELEGRAM_URL = "https://telegram.org/";
    private static final String DISCORD_URL = "https://discord.com/";
    private static final String WEBSITE_URL = "https://fabricmc.net/";

    private final List<MenuButton> linkButtons = new ArrayList<>();
    private MenuButton modsButton;

    private int logicalWidth;
    private int logicalHeight;
    private float pixelRatio = 1.0f;

    public FoxzeringTitleScreen() {
        super(Component.literal("Foxzering"));
    }

    @Override
    protected void init() {
        super.init();
        frameTimer.reset();
        introAnim.snap(0f);
        introAnim.setTarget(1f);
        rebuildButtons();
        updateViewportMetrics();
    }

    private void rebuildButtons() {
        primaryButtons.clear();
        secondaryButtons.clear();

        Minecraft mc = Minecraft.getInstance();

        linkButtons.clear();
        addLink("TikTok", TIKTOK_URL);
        addLink("Telegram", TELEGRAM_URL);
        addLink("Discord", DISCORD_URL);
        addLink("Website", WEBSITE_URL);
        modsButton = FabricLoader.getInstance().isModLoaded("modmenu")
                ? new MenuButton("Mods", false, this::openModMenu)
                : null;

        primaryButtons.add(new MenuButton("Singleplayer", false,
                () -> mc.setScreen(new SelectWorldScreen(this))));
        primaryButtons.add(new MenuButton("Multiplayer", false,
                () -> mc.setScreen(new JoinMultiplayerScreen(this))));
        primaryButtons.add(new MenuButton("Foxzering Client", false,
                () -> mc.setScreen(new FoxzeringSettingsScreen())));
        primaryButtons.add(new MenuButton("Minecraft Settings", false,
                () -> mc.setScreen(new OptionsScreen(this, mc.options))));
        primaryButtons.add(new MenuButton("Quit Game", true, mc::stop));

        secondaryButtons.add(new MenuButton("Language", false,
                () -> mc.setScreen(new LanguageSelectScreen(this, mc.options, mc.getLanguageManager()))));
        secondaryButtons.add(new MenuButton("Accessibility", false,
                () -> mc.setScreen(new AccessibilityOptionsScreen(this, mc.options))));
        secondaryButtons.add(new MenuButton("Realms", false,
                () -> mc.setScreen(new RealmsMainScreen(this))));
        secondaryButtons.add(new MenuButton("Screenshots", false,
                () -> mc.setScreen(new ScreenshotManagerScreen(this))));
    }

    private void addLink(String label, String url) {
        linkButtons.add(new MenuButton(label, false, () -> Util.getPlatform().openUri(URI.create(url))));
    }

    private void openModMenu() {
        try {
            Object screen = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi")
                    .getMethod("createModsScreen", Screen.class)
                    .invoke(null, this);
            Minecraft.getInstance().setScreen((Screen) screen);
        } catch (ReflectiveOperationException e) {
            FoxzeringClient.LOGGER.warn("Could not open Mod Menu", e);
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
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

    }

    private void updateViewportMetrics() {
        Window window = Minecraft.getInstance().getWindow();
        int fbW = Math.max(1, window.getWidth());
        int fbH = Math.max(1, window.getHeight());

        pixelRatio = Math.max(1.0f, Math.min(fbW / 960f, fbH / 600f));
        logicalWidth = Math.max(1, Math.round(fbW / pixelRatio));
        logicalHeight = Math.max(1, Math.round(fbH / pixelRatio));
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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        updateViewportMetrics();

        float dt = frameTimer.tick();
        float introT = introAnim.update(dt);

        double uiMouseX = toUiMouseX(mouseX);
        double uiMouseY = toUiMouseY(mouseY);

        Theme.ThemePreset theme = Theme.getActive();
        int canvasColor = "obsidian".equals(theme.id()) ? DEFAULT_CANVAS : theme.canvas();

        UiRenderer ui = UiRenderer.getInstance();
        ui.beginFrame(logicalWidth, logicalHeight, pixelRatio);
        try {

            ui.drawRect(0f, 0f, logicalWidth, logicalHeight, canvasColor);

            renderAnimatedBackground(ui, theme);

            float btnW = AnimationUtil.clamp(logicalWidth * 0.28f, 240f, Math.min(340f, logicalWidth - 48f));
            float btnH = logicalHeight < 520 ? 34f : 38f;
            float btnGap = 8f;
            float modsSize = 52f;
            // Singleplayer, Multiplayer, the settings row and Quit: four rows, plus Mods.
            float primaryTotalH = 4 * btnH + 3 * btnGap + (modsButton != null ? modsSize + btnGap : 0f);

            float pillH = 28f;
            float pillGap = 8f;
            float secondaryRowW = Math.max(btnW, Math.min(380f, logicalWidth - 48f));
            float pillW = (secondaryRowW - pillGap * (secondaryButtons.size() - 1)) / secondaryButtons.size();

            float headerH = 88f;
            float headerGap = 24f;
            float footerGap = 16f;
            float totalStackH = headerH + headerGap + primaryTotalH + footerGap + pillH;

            float stackTop = Math.max(24f, (logicalHeight - totalStackH) * 0.5f - 8f);
            float centerX = logicalWidth * 0.5f;

            float slideY = AnimationUtil.lerp(10f, 0f, introT);
            ui.pushTransform(introT, 1f, centerX, logicalHeight * 0.5f);

            renderBranding(ui, centerX, stackTop + slideY, theme);

            float btnX = Math.round(centerX - btnW * 0.5f);
            float curY = Math.round(stackTop + headerH + headerGap + slideY);

            float halfW = (btnW - btnGap) * 0.5f;
            for (int i = 0; i < primaryButtons.size(); i++) {
                MenuButton button = primaryButtons.get(i);
                if (i == 2) {
                    button.rect = new HitRect(btnX, curY, halfW, btnH);
                } else if (i == 3) {
                    button.rect = new HitRect(btnX + halfW + btnGap, curY, halfW, btnH);
                } else {
                    button.rect = new HitRect(btnX, curY, btnW, btnH);
                }
                drawButton(ui, button, uiMouseX, uiMouseY, dt, theme);
                if (i != 2) {
                    curY += btnH + btnGap;
                }
                if (i == 3 && modsButton != null) {
                    modsButton.rect = new HitRect(Math.round(centerX - modsSize * 0.5f), curY, modsSize, modsSize);
                    drawButton(ui, modsButton, uiMouseX, uiMouseY, dt, theme);
                    curY += modsSize + btnGap;
                }
            }

            float linkW = 76f;
            float linkH = 30f;
            float linkX = logicalWidth - linkW - 28f;
            float linkY = Math.round((logicalHeight - linkButtons.size() * (linkH + btnGap)) * 0.5f);
            for (MenuButton link : linkButtons) {
                link.rect = new HitRect(linkX, linkY, linkW, linkH);
                link.hoverAnim.setTarget(link.rect.contains(uiMouseX, uiMouseY) ? 1f : 0f);
                renderSecondaryPill(ui, link, link.hoverAnim.update(dt), theme);
                linkY += linkH + btnGap;
            }

            float pillStartX = Math.round(centerX - secondaryRowW * 0.5f);
            float pillY = Math.round(curY - btnGap + footerGap);
            for (int i = 0; i < secondaryButtons.size(); i++) {
                MenuButton pill = secondaryButtons.get(i);
                float px = Math.round(pillStartX + i * (pillW + pillGap));
                pill.rect = new HitRect(px, pillY, pillW, pillH);
                boolean hovered = pill.rect.contains(uiMouseX, uiMouseY);
                pill.hoverAnim.setTarget(hovered ? 1f : 0f);
                float ht = pill.hoverAnim.update(dt);
                renderSecondaryPill(ui, pill, ht, theme);
            }

            ui.popTransform();

            ui.drawText(FontManager.MONO_REGULAR, 10.5f, 18f, logicalHeight - 16f,
                    "FOXZERING CLIENT", theme.textMuted(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_BOTTOM);
            ui.drawText(FontManager.MONO_REGULAR, 10.5f, logicalWidth - 18f, logicalHeight - 16f,
                    "MINECRAFT 1.21.11", theme.textMuted(), UiRenderer.ALIGN_RIGHT | UiRenderer.ALIGN_BOTTOM);
        } finally {
            ui.endFrame();
        }
    }

    private void drawButton(UiRenderer ui, MenuButton button, double mx, double my, float dt, Theme.ThemePreset theme) {
        button.hoverAnim.setTarget(button.rect.contains(mx, my) ? 1f : 0f);
        renderPrimaryButton(ui, button, button.hoverAnim.update(dt), theme);
    }

    private void renderAnimatedBackground(UiRenderer ui, Theme.ThemePreset theme) {
        ui.drawImageCover("background.jpg", 0f, 0f, logicalWidth, logicalHeight);
        ui.drawRect(0f, 0f, logicalWidth, logicalHeight, 0x55000000);

        float margin = 20f;
        float bracket = 16f;
        int cornerColor = withAlpha(theme.borderHover(), 0.45f);

        ui.drawLine(margin, margin, margin + bracket, margin, 1f, cornerColor);
        ui.drawLine(margin, margin, margin, margin + bracket, 1f, cornerColor);

        ui.drawLine(logicalWidth - margin - bracket, margin, logicalWidth - margin, margin, 1f, cornerColor);
        ui.drawLine(logicalWidth - margin, margin, logicalWidth - margin, margin + bracket, 1f, cornerColor);

        ui.drawLine(margin, logicalHeight - margin, margin + bracket, logicalHeight - margin, 1f, cornerColor);
        ui.drawLine(margin, logicalHeight - margin - bracket, margin, logicalHeight - margin, 1f, cornerColor);

        ui.drawLine(logicalWidth - margin - bracket, logicalHeight - margin, logicalWidth - margin, logicalHeight - margin, 1f, cornerColor);
        ui.drawLine(logicalWidth - margin, logicalHeight - margin - bracket, logicalWidth - margin, logicalHeight - margin, 1f, cornerColor);
    }

    private void renderBranding(UiRenderer ui, float centerX, float topY, Theme.ThemePreset theme) {

        float logoSize = 34f;
        float titleSize = 30f;
        String title = "FOXZERING CLIENT";
        float titleW = ui.measureText(FontManager.INTER_SEMIBOLD, titleSize, title);
        float startX = Math.round(centerX - (logoSize + 10f + titleW) * 0.5f);
        float titleY = topY + 36f;
        ui.drawLogo(startX, titleY - logoSize * 0.5f, logoSize);
        ui.drawText(FontManager.INTER_SEMIBOLD, titleSize, startX + logoSize + 10f, titleY,
                title, theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        String badgeText = "1.0.0 \u2022 MC 1.21.11";
        float badgeTextW = ui.measureText(FontManager.MONO_REGULAR, 10.5f, badgeText);
        float badgeW = badgeTextW + 20f;
        float badgeH = 20f;
        float badgeX = Math.round(centerX - badgeW * 0.5f);
        float badgeY = Math.round(topY + 68f);

        ui.drawRoundedRect(badgeX, badgeY, badgeW, badgeH, 10f, theme.surface());
        ui.drawRoundedRectOutline(badgeX, badgeY, badgeW, badgeH, 10f, 1f, theme.border());
        ui.drawText(FontManager.MONO_REGULAR, 10.5f, centerX, badgeY + badgeH * 0.5f,
                badgeText, theme.textSecondary(), UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
    }

    private void renderPrimaryButton(UiRenderer ui, MenuButton button, float hoverT, Theme.ThemePreset theme) {
        HitRect r = button.rect;
        int bg = AnimationUtil.lerpColor(theme.surface(), theme.surfaceElevated(), hoverT);
        int hoverBorder = button.danger ? theme.danger() : theme.accent();
        int border = AnimationUtil.lerpColor(theme.border(), hoverBorder, hoverT);
        int textColor = button.danger
                ? AnimationUtil.lerpColor(theme.textSecondary(), theme.danger(), hoverT)
                : AnimationUtil.lerpColor(theme.textPrimary(), theme.accentHover(), hoverT * 0.35f);

        ui.drawRoundedRect(r.x(), r.y(), r.w(), r.h(), 6f, bg);
        ui.drawRoundedRectOutline(r.x(), r.y(), r.w(), r.h(), 6f, 1f, border);

        if (hoverT > 0.02f) {
            int barColor = withAlpha(button.danger ? theme.danger() : theme.accent(), hoverT);
            ui.drawRoundedRect(r.x() + 1f, r.y() + 8f, 2.5f, r.h() - 16f, 1.25f, barColor);
        }

        ui.drawText(FontManager.INTER_MEDIUM, 13f, r.x() + r.w() * 0.5f, r.y() + r.h() * 0.5f,
                button.label, textColor, UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
    }

    private void renderSecondaryPill(UiRenderer ui, MenuButton pill, float hoverT, Theme.ThemePreset theme) {
        HitRect r = pill.rect;
        int bg = AnimationUtil.lerpColor(theme.surface(), theme.surfaceElevated(), hoverT);
        int border = AnimationUtil.lerpColor(theme.border(), theme.borderHover(), hoverT);
        int textColor = AnimationUtil.lerpColor(theme.textSecondary(), theme.textPrimary(), hoverT);

        ui.drawRoundedRect(r.x(), r.y(), r.w(), r.h(), 6f, bg);
        ui.drawRoundedRectOutline(r.x(), r.y(), r.w(), r.h(), 6f, 1f, border);

        ui.drawText(FontManager.INTER_MEDIUM, 11f, r.x() + r.w() * 0.5f, r.y() + r.h() * 0.5f,
                pill.label, textColor, UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            double mx = toUiMouseX(event.x());
            double my = toUiMouseY(event.y());

            for (MenuButton button : primaryButtons) {
                if (button.rect.contains(mx, my)) {
                    button.action.run();
                    return true;
                }
            }
            if (modsButton != null && modsButton.rect.contains(mx, my)) {
                modsButton.action.run();
                return true;
            }
            for (MenuButton link : linkButtons) {
                if (link.rect.contains(mx, my)) {
                    link.action.run();
                    return true;
                }
            }
            for (MenuButton pill : secondaryButtons) {
                if (pill.rect.contains(mx, my)) {
                    pill.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        KeyMapping settingsKey = FoxzeringClient.getSettingsGuiKey();
        if (event.key() == GLFW.GLFW_KEY_RIGHT_SHIFT || (settingsKey != null && settingsKey.matches(event))) {
            Minecraft.getInstance().setScreen(new FoxzeringSettingsScreen());
            return true;
        }
        return super.keyPressed(event);
    }

    private static int withAlpha(int argb, float alpha01) {
        int a = Math.round(((argb >>> 24) & 0xFF) * AnimationUtil.clamp(alpha01, 0f, 1f));
        return (a << 24) | (argb & 0x00FFFFFF);
    }
}
