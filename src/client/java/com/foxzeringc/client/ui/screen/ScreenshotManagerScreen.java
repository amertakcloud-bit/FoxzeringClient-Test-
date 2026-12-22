package com.foxzeringc.client.ui.screen;

import com.foxzeringc.client.compat.Keys;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.renderpearl.backend.opengl.GlTexture;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.foxzeringc.client.ui.render.AnimationUtil;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public class ScreenshotManagerScreen extends Screen {

    private static final Logger LOGGER = LoggerFactory.getLogger("Foxzering/Screenshots");

    private static final float WINDOW_RADIUS = 10f;
    private static final float CARD_RADIUS = 6f;
    private static final float TOP_BAR_HEIGHT = 54f;
    private static final float CONTENT_PADDING = 20f;
    private static final float CARD_GAP = 14f;
    private static final float CARD_FOOTER_HEIGHT = 44f;
    private static final int MAX_UPLOADS_PER_FRAME = 3;

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT).withZone(ZoneId.systemDefault());

    private record HitRect(float x, float y, float w, float h) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private static final class ScreenshotEntry {
        final Path path;
        final String fileName;
        final long lastModifiedMs;
        final long fileSizeBytes;
        final String formattedDate;
        final String formattedSize;

        Identifier textureId;
        DynamicTexture dynamicTexture;
        int nvgImageHandle = -1;
        int imageWidth;
        int imageHeight;
        boolean loadAttempted;
        boolean loadFailed;
        HitRect cardRect = new HitRect(0, 0, 0, 0);

        ScreenshotEntry(Path path, long lastModifiedMs, long fileSizeBytes) {
            this.path = path;
            this.fileName = path.getFileName().toString();
            this.lastModifiedMs = lastModifiedMs;
            this.fileSizeBytes = fileSizeBytes;
            this.formattedDate = DATE_FORMAT.format(Instant.ofEpochMilli(lastModifiedMs));
            this.formattedSize = formatBytes(fileSizeBytes);
        }

        private static String formatBytes(long bytes) {
            if (bytes < 1024L) {
                return bytes + " B";
            }
            double kb = bytes / 1024.0;
            if (kb < 1024.0) {
                return String.format(Locale.ROOT, "%.0f KB", kb);
            }
            return String.format(Locale.ROOT, "%.1f MB", kb / 1024.0);
        }
    }

    private final Screen parent;
    private final AnimationUtil.FrameTimer frameTimer = new AnimationUtil.FrameTimer();
    private final AnimationUtil.SmoothValue openAnim = new AnimationUtil.SmoothValue(0f, 150f);
    private final AnimationUtil.KineticScroller gridScroller = new AnimationUtil.KineticScroller();

    private final List<ScreenshotEntry> entries = new ArrayList<>();
    private Path screenshotsDir;
    private ScreenshotEntry selectedEntry;
    private boolean confirmDelete;
    private boolean disposed;

    private String statusBanner = "";
    private float statusBannerTimer;

    private int logicalWidth;
    private int logicalHeight;
    private float pixelRatio = 1.0f;
    private float winX;
    private float winY;
    private float winW;
    private float winH;

    private HitRect backBtnRect = new HitRect(0, 0, 0, 0);
    private HitRect openFolderBtnRect = new HitRect(0, 0, 0, 0);
    private HitRect refreshBtnRect = new HitRect(0, 0, 0, 0);
    private HitRect contentViewportRect = new HitRect(0, 0, 0, 0);

    private HitRect previewCloseBtnRect = new HitRect(0, 0, 0, 0);
    private HitRect copyBtnRect = new HitRect(0, 0, 0, 0);
    private HitRect deleteBtnRect = new HitRect(0, 0, 0, 0);
    private HitRect confirmDeleteBtnRect = new HitRect(0, 0, 0, 0);
    private HitRect cancelDeleteBtnRect = new HitRect(0, 0, 0, 0);

    public ScreenshotManagerScreen(Screen parent) {
        super(Component.literal("Screenshot Manager"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        disposed = false;
        frameTimer.reset();
        openAnim.snap(0f);
        openAnim.setTarget(1f);
        updateViewportMetrics();
        scanScreenshots();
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
        navigateBack();
    }

    @Override
    public void removed() {
        disposed = true;
        releaseAllTextures();
        super.removed();
    }

    private void navigateBack() {
        Minecraft.getInstance().gui.setScreen(parent);
    }

    private void scanScreenshots() {
        releaseAllTextures();
        entries.clear();
        selectedEntry = null;
        confirmDelete = false;
        gridScroller.reset();

        screenshotsDir = Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots");
        if (!Files.isDirectory(screenshotsDir)) {
            return;
        }

        List<ScreenshotEntry> found = new ArrayList<>();
        try (Stream<Path> stream = Files.list(screenshotsDir)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                    .forEach(p -> {
                        try {
                            long mtime = Files.getLastModifiedTime(p).toMillis();
                            long size = Files.size(p);
                            found.add(new ScreenshotEntry(p, mtime, size));
                        } catch (IOException e) {
                            LOGGER.warn("Failed to stat screenshot {}", p, e);
                        }
                    });
        } catch (IOException e) {
            LOGGER.error("Failed to scan screenshots directory {}", screenshotsDir, e);
            setStatusBanner("Failed to scan screenshots folder.");
        }

        found.sort(Comparator
                .comparingLong((ScreenshotEntry e) -> e.lastModifiedMs)
                .reversed()
                .thenComparing(e -> e.fileName, Comparator.reverseOrder()));
        entries.addAll(found);
    }

    private void loadPendingThumbnails(long vg) {
        if (disposed || minecraft == null) {
            return;
        }
        int loadedThisFrame = 0;
        for (int i = 0; i < entries.size() && loadedThisFrame < MAX_UPLOADS_PER_FRAME; i++) {
            ScreenshotEntry entry = entries.get(i);
            if (!entry.loadAttempted) {
                loadThumbnail(vg, entry, i);
                loadedThisFrame++;
            }
        }
    }

    private void loadThumbnail(long vg, ScreenshotEntry entry, int index) {
        entry.loadAttempted = true;
        if (!Files.isRegularFile(entry.path)) {
            entry.loadFailed = true;
            return;
        }

        try (InputStream in = Files.newInputStream(entry.path)) {
            NativeImage image = NativeImage.read(in);
            int w = image.getWidth();
            int h = image.getHeight();
            if (w <= 0 || h <= 0) {
                image.close();
                entry.loadFailed = true;
                return;
            }

            Identifier id = Identifier.fromNamespaceAndPath("foxzering-client", "screenshot_thumb_" + index + "_" + System.nanoTime());
            DynamicTexture dynTex = new DynamicTexture(() -> "foxzering-client_screenshot_" + index, image);
            minecraft.getTextureManager().register(id, dynTex);

            entry.textureId = id;
            entry.dynamicTexture = dynTex;
            entry.imageWidth = w;
            entry.imageHeight = h;

            if (dynTex.getTexture() instanceof GlTexture glTex) {
                entry.nvgImageHandle = NanoVGGL3.nvglCreateImageFromHandle(
                        vg, glTex.glId(), w, h, NanoVGGL3.NVG_IMAGE_NODELETE);
            } else {
                entry.loadFailed = true;
            }
        } catch (Throwable t) {
            LOGGER.warn("Failed to load screenshot thumbnail {}", entry.fileName, t);
            entry.loadFailed = true;
            releaseEntryTexture(entry);
        }
    }

    private void releaseAllTextures() {
        for (ScreenshotEntry entry : entries) {
            releaseEntryTexture(entry);
        }
    }

    private void releaseEntryTexture(ScreenshotEntry entry) {
        if (entry.nvgImageHandle != -1) {
            long vg = UiRenderer.getInstance().getVg();
            if (vg != 0L) {
                NanoVG.nvgDeleteImage(vg, entry.nvgImageHandle);
            }
            entry.nvgImageHandle = -1;
        }
        if (entry.textureId != null && minecraft != null) {
            minecraft.getTextureManager().release(entry.textureId);
            entry.textureId = null;
        }
        if (entry.dynamicTexture != null) {
            entry.dynamicTexture.close();
            entry.dynamicTexture = null;
        }
    }

    private void updateViewportMetrics() {
        Window window = Minecraft.getInstance().getWindow();
        int fbW = Math.max(1, window.getWidth());
        int fbH = Math.max(1, window.getHeight());

        pixelRatio = fbH >= 1800 ? 2.0f : 1.0f;
        logicalWidth = Math.max(1, Math.round(fbW / pixelRatio));
        logicalHeight = Math.max(1, Math.round(fbH / pixelRatio));

        winW = AnimationUtil.clamp(logicalWidth * 0.78f, Math.min(700f, logicalWidth - 32f), Math.min(1120f, logicalWidth - 32f));
        winH = AnimationUtil.clamp(logicalHeight * 0.80f, Math.min(480f, logicalHeight - 32f), Math.min(740f, logicalHeight - 32f));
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

        double uiMouseX = toUiMouseX(mouseX);
        double uiMouseY = toUiMouseY(mouseY);

        Theme.ThemePreset theme = Theme.getActive();
        UiRenderer ui = UiRenderer.getInstance();
        ui.beginFrame(logicalWidth, logicalHeight, pixelRatio);
        try {
            loadPendingThumbnails(ui.getVg());

            ui.drawRect(0f, 0f, logicalWidth, logicalHeight, withAlpha(0xFF000000, openT * 0.55f));

            float scale = AnimationUtil.lerp(0.97f, 1.0f, openT);
            ui.pushTransform(openT, scale, winX + winW * 0.5f, winY + winH * 0.5f);

            ui.drawRoundedRect(winX, winY, winW, winH, WINDOW_RADIUS, theme.canvas());

            renderTopBar(ui, uiMouseX, uiMouseY, theme);

            float vx = winX;
            float vy = winY + TOP_BAR_HEIGHT;
            float vw = winW;
            float vh = winH - TOP_BAR_HEIGHT;
            contentViewportRect = new HitRect(vx, vy, vw, vh);

            if (selectedEntry != null) {
                renderPreviewView(ui, vx, vy, vw, vh, uiMouseX, uiMouseY, theme);
            } else {
                renderGridView(ui, vx, vy, vw, vh, uiMouseX, uiMouseY, dt, theme);
            }

            if (statusBannerTimer > 0f && !statusBanner.isEmpty()) {
                float bannerW = Math.min(vw - 40f, ui.measureText(FontManager.INTER_MEDIUM, 11.5f, statusBanner) + 28f);
                float bannerX = winX + (winW - bannerW) * 0.5f;
                float bannerY = winY + winH - 42f;
                ui.drawRoundedRect(bannerX, bannerY, bannerW, 28f, 6f, theme.surfaceElevated());
                ui.drawRoundedRectOutline(bannerX, bannerY, bannerW, 28f, 6f, 1f, theme.accent());
                ui.drawText(FontManager.INTER_MEDIUM, 11.5f, bannerX + bannerW * 0.5f, bannerY + 14f,
                        statusBanner, theme.textPrimary(), UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
            }

            ui.drawRoundedRectOutline(winX, winY, winW, winH, WINDOW_RADIUS, 1f, theme.border());
            ui.popTransform();
        } finally {
            ui.endFrame();
        }
    }

    private void renderTopBar(UiRenderer ui, double mouseX, double mouseY, Theme.ThemePreset theme) {
        ui.drawLine(winX + 1f, winY + TOP_BAR_HEIGHT, winX + winW - 1f, winY + TOP_BAR_HEIGHT, 1f, theme.border());

        backBtnRect = new HitRect(winX + 16f, winY + 12f, 76f, 30f);
        drawFlatButton(ui, backBtnRect, "Back", mouseX, mouseY, theme, false, false);

        ui.drawText(FontManager.INTER_SEMIBOLD, 14.5f, winX + 106f, winY + TOP_BAR_HEIGHT * 0.5f,
                "Screenshot Manager", theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        String countLabel = entries.size() + (entries.size() == 1 ? " screenshot" : " screenshots");
        float titleW = ui.measureText(FontManager.INTER_SEMIBOLD, 14.5f, "Screenshot Manager");
        ui.drawText(FontManager.MONO_REGULAR, 11f, winX + 118f + titleW, winY + TOP_BAR_HEIGHT * 0.5f,
                countLabel, theme.textMuted(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        openFolderBtnRect = new HitRect(winX + winW - 128f, winY + 12f, 112f, 30f);
        refreshBtnRect = new HitRect(winX + winW - 214f, winY + 12f, 78f, 30f);
        drawFlatButton(ui, refreshBtnRect, "Refresh", mouseX, mouseY, theme, false, false);
        drawFlatButton(ui, openFolderBtnRect, "Open Folder", mouseX, mouseY, theme, false, false);
    }

    private void renderGridView(UiRenderer ui, float vx, float vy, float vw, float vh,
                                double mouseX, double mouseY, float dt, Theme.ThemePreset theme) {
        if (entries.isEmpty()) {
            ui.drawText(FontManager.INTER_SEMIBOLD, 14f, vx + vw * 0.5f, vy + vh * 0.5f - 10f,
                    "No screenshots found", theme.textPrimary(), UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
            ui.drawText(FontManager.MONO_REGULAR, 11f, vx + vw * 0.5f, vy + vh * 0.5f + 14f,
                    "Press F2 in-game to capture a screenshot", theme.textMuted(), UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
            return;
        }

        float gridX = vx + CONTENT_PADDING;
        float gridW = vw - CONTENT_PADDING * 2f - 8f;
        int cols = Math.max(2, (int) ((gridW + CARD_GAP) / (210f + CARD_GAP)));
        float cardW = (gridW - CARD_GAP * (cols - 1)) / cols;
        float thumbH = Math.round(cardW * 9f / 16f);
        float cardH = thumbH + CARD_FOOTER_HEIGHT;

        int rows = (int) Math.ceil(entries.size() / (double) cols);
        float totalH = rows * cardH + Math.max(0, rows - 1) * CARD_GAP + CONTENT_PADDING * 2f;
        float maxScroll = Math.max(0f, totalH - vh);

        gridScroller.setMaxScroll(maxScroll);
        gridScroller.update(dt);
        float scrollY = gridScroller.getOffset();

        ui.pushScissor(vx, vy + 1f, vw, vh - 2f);

        for (int i = 0; i < entries.size(); i++) {
            ScreenshotEntry entry = entries.get(i);
            int col = i % cols;
            int row = i / cols;

            float cx = gridX + col * (cardW + CARD_GAP);
            float cy = vy + CONTENT_PADDING + row * (cardH + CARD_GAP) - scrollY;
            entry.cardRect = new HitRect(cx, cy, cardW, cardH);

            if (cy + cardH < vy || cy > vy + vh) {
                continue;
            }

            boolean hovered = entry.cardRect.contains(mouseX, mouseY) && contentViewportRect.contains(mouseX, mouseY);
            ui.drawRoundedRect(cx, cy, cardW, cardH, CARD_RADIUS, theme.surface());

            float imgPad = 4f;
            float imgX = cx + imgPad;
            float imgY = cy + imgPad;
            float imgW = cardW - imgPad * 2f;
            float imgH = thumbH - imgPad;

            if (entry.nvgImageHandle != -1) {
                drawImageCover(ui.getVg(), entry.nvgImageHandle, entry.imageWidth, entry.imageHeight,
                        imgX, imgY, imgW, imgH, 4f);
            } else {
                ui.drawRoundedRect(imgX, imgY, imgW, imgH, 4f, theme.surfaceElevated());
                String placeholder = entry.loadFailed ? "Invalid PNG" : "Loading...";
                ui.drawText(FontManager.MONO_REGULAR, 10.5f, imgX + imgW * 0.5f, imgY + imgH * 0.5f,
                        placeholder, theme.textMuted(), UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
            }

            String displayName = truncateText(ui, FontManager.INTER_MEDIUM, 11.5f, entry.fileName, cardW - 18f);
            ui.drawText(FontManager.INTER_MEDIUM, 11.5f, cx + 9f, cy + thumbH + 14f,
                    displayName, theme.textPrimary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

            String meta = entry.formattedDate + "  |  " + entry.formattedSize;
            ui.drawText(FontManager.MONO_REGULAR, 9.5f, cx + 9f, cy + thumbH + 31f,
                    meta, theme.textMuted(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

            int border = hovered ? theme.accent() : theme.border();
            ui.drawRoundedRectOutline(cx, cy, cardW, cardH, CARD_RADIUS, hovered ? 1.5f : 1f, border);
        }

        ui.popScissor();

        if (maxScroll > 0f) {
            renderScrollbar(ui, vx + vw - 7f, vy + 8f, vh - 16f, gridScroller, totalH, vh, theme);
        }
    }

    private void renderPreviewView(UiRenderer ui, float vx, float vy, float vw, float vh,
                                   double mouseX, double mouseY, Theme.ThemePreset theme) {
        ScreenshotEntry entry = selectedEntry;
        float pad = CONTENT_PADDING;
        float footerH = 56f;
        float imgBoxX = vx + pad;
        float imgBoxY = vy + pad;
        float imgBoxW = vw - pad * 2f;
        float imgBoxH = vh - pad * 2f - footerH;

        ui.drawRoundedRect(imgBoxX, imgBoxY, imgBoxW, imgBoxH, CARD_RADIUS, theme.surface());
        ui.drawRoundedRectOutline(imgBoxX, imgBoxY, imgBoxW, imgBoxH, CARD_RADIUS, 1f, theme.border());

        if (entry.nvgImageHandle != -1 && entry.imageWidth > 0 && entry.imageHeight > 0) {
            float innerPad = 10f;
            float availW = Math.max(1f, imgBoxW - innerPad * 2f);
            float availH = Math.max(1f, imgBoxH - innerPad * 2f);
            float scale = Math.min(availW / entry.imageWidth, availH / entry.imageHeight);
            float drawW = entry.imageWidth * scale;
            float drawH = entry.imageHeight * scale;
            float drawX = imgBoxX + (imgBoxW - drawW) * 0.5f;
            float drawY = imgBoxY + (imgBoxH - drawH) * 0.5f;
            drawImageContain(ui.getVg(), entry.nvgImageHandle, drawX, drawY, drawW, drawH, 4f);
        } else {
            ui.drawText(FontManager.MONO_REGULAR, 12f, imgBoxX + imgBoxW * 0.5f, imgBoxY + imgBoxH * 0.5f,
                    entry.loadFailed ? "Failed to decode screenshot" : "Loading preview...",
                    theme.textMuted(), UiRenderer.ALIGN_CENTER | UiRenderer.ALIGN_MIDDLE);
        }

        float barY = imgBoxY + imgBoxH + 14f;
        String infoText = entry.fileName + "  (" + entry.imageWidth + "x" + entry.imageHeight + ", " + entry.formattedSize + ")";
        ui.drawText(FontManager.MONO_REGULAR, 11f, imgBoxX, barY + 17f,
                truncateText(ui, FontManager.MONO_REGULAR, 11f, infoText, Math.max(120f, imgBoxW - 410f)),
                theme.textSecondary(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        float rightX = vx + vw - pad;
        previewCloseBtnRect = new HitRect(rightX - 96f, barY, 96f, 34f);
        drawFlatButton(ui, previewCloseBtnRect, "Grid View", mouseX, mouseY, theme, false, false);

        if (confirmDelete) {
            cancelDeleteBtnRect = new HitRect(rightX - 182f, barY, 76f, 34f);
            confirmDeleteBtnRect = new HitRect(rightX - 310f, barY, 118f, 34f);
            copyBtnRect = new HitRect(0, 0, 0, 0);
            deleteBtnRect = new HitRect(0, 0, 0, 0);

            drawFlatButton(ui, confirmDeleteBtnRect, "Confirm Delete", mouseX, mouseY, theme, false, true);
            drawFlatButton(ui, cancelDeleteBtnRect, "Cancel", mouseX, mouseY, theme, false, false);
        } else {
            deleteBtnRect = new HitRect(rightX - 190f, barY, 84f, 34f);
            copyBtnRect = new HitRect(rightX - 344f, barY, 144f, 34f);
            confirmDeleteBtnRect = new HitRect(0, 0, 0, 0);
            cancelDeleteBtnRect = new HitRect(0, 0, 0, 0);

            drawFlatButton(ui, copyBtnRect, "Copy to Clipboard", mouseX, mouseY, theme, true, false);
            drawFlatButton(ui, deleteBtnRect, "Delete", mouseX, mouseY, theme, false, true);
        }
    }

    private void drawImageCover(long vg, int imageHandle, int imgW, int imgH,
                                float x, float y, float w, float h, float radius) {
        if (imgW <= 0 || imgH <= 0 || w <= 0 || h <= 0) {
            return;
        }
        float scale = Math.max(w / imgW, h / imgH);
        float drawW = imgW * scale;
        float drawH = imgH * scale;
        float drawX = x + (w - drawW) * 0.5f;
        float drawY = y + (h - drawH) * 0.5f;

        try (NVGPaint paint = NVGPaint.calloc()) {
            NanoVG.nvgImagePattern(vg, drawX, drawY, drawW, drawH, 0f, imageHandle, 1.0f, paint);
            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgRoundedRect(vg, x, y, w, h, radius);
            NanoVG.nvgFillPaint(vg, paint);
            NanoVG.nvgFill(vg);
        }
    }

    private void drawImageContain(long vg, int imageHandle, float x, float y, float w, float h, float radius) {
        if (w <= 0 || h <= 0) {
            return;
        }
        try (NVGPaint paint = NVGPaint.calloc()) {
            NanoVG.nvgImagePattern(vg, x, y, w, h, 0f, imageHandle, 1.0f, paint);
            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgRoundedRect(vg, x, y, w, h, radius);
            NanoVG.nvgFillPaint(vg, paint);
            NanoVG.nvgFill(vg);
        }
    }

    private void drawFlatButton(UiRenderer ui, HitRect rect, String label,
                                double mouseX, double mouseY, Theme.ThemePreset theme,
                                boolean accent, boolean danger) {
        boolean hovered = rect.contains(mouseX, mouseY);
        int bg;
        int border;
        int text;
        if (danger) {
            bg = hovered ? theme.danger() : theme.surface();
            border = theme.danger();
            text = hovered ? theme.canvas() : theme.danger();
        } else if (accent) {
            bg = hovered ? theme.accentHover() : theme.accent();
            border = bg;
            text = theme.canvas();
        } else {
            bg = hovered ? theme.surfaceElevated() : theme.surface();
            border = hovered ? theme.borderHover() : theme.border();
            text = theme.textPrimary();
        }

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
        if (totalH <= viewH || trackH <= 10f) {
            return;
        }
        float ratio = AnimationUtil.clamp(viewH / totalH, 0.08f, 1.0f);
        float thumbH = Math.max(24f, trackH * ratio);
        float scrollRatio = scroller.getMaxScroll() > 0f ? scroller.getOffset() / scroller.getMaxScroll() : 0f;
        float thumbY = y + (trackH - thumbH) * scrollRatio;
        ui.drawRoundedRect(x, thumbY, 4f, thumbH, 2f, theme.borderHover());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != Keys.MOUSE_LEFT) {
            return super.mouseClicked(event, doubleClick);
        }

        double mx = toUiMouseX(event.x());
        double my = toUiMouseY(event.y());

        if (backBtnRect.contains(mx, my)) {
            navigateBack();
            return true;
        }
        if (openFolderBtnRect.contains(mx, my)) {
            if (screenshotsDir != null) {
                try {
                    Files.createDirectories(screenshotsDir);
                } catch (IOException ignored) {
                }
                com.mojang.blaze3d.Blaze3D.openPath(screenshotsDir.toFile().toPath());
            }
            return true;
        }
        if (refreshBtnRect.contains(mx, my)) {
            scanScreenshots();
            setStatusBanner("Screenshots refreshed.");
            return true;
        }

        if (selectedEntry != null) {
            if (previewCloseBtnRect.contains(mx, my)) {
                selectedEntry = null;
                confirmDelete = false;
                return true;
            }
            if (confirmDelete) {
                if (confirmDeleteBtnRect.contains(mx, my)) {
                    deleteSelectedScreenshot();
                    return true;
                }
                if (cancelDeleteBtnRect.contains(mx, my)) {
                    confirmDelete = false;
                    return true;
                }
            } else {
                if (copyBtnRect.contains(mx, my)) {
                    copyScreenshotToClipboard(selectedEntry);
                    return true;
                }
                if (deleteBtnRect.contains(mx, my)) {
                    confirmDelete = true;
                    return true;
                }
            }
            return true;
        }

        if (contentViewportRect.contains(mx, my)) {
            for (ScreenshotEntry entry : entries) {
                if (entry.cardRect.contains(mx, my)) {
                    selectedEntry = entry;
                    confirmDelete = false;
                    return true;
                }
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double mx = toUiMouseX(mouseX);
        double my = toUiMouseY(mouseY);
        if (selectedEntry == null && contentViewportRect.contains(mx, my)) {
            gridScroller.onWheel(scrollY);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == Keys.KEY_ESCAPE) {
            if (confirmDelete) {
                confirmDelete = false;
            } else if (selectedEntry != null) {
                selectedEntry = null;
            } else {
                navigateBack();
            }
            return true;
        }
        return super.keyPressed(event);
    }

    private void copyScreenshotToClipboard(ScreenshotEntry entry) {
        try {
            BufferedImage image = ImageIO.read(entry.path.toFile());
            if (image == null) {
                setStatusBanner("Failed to read screenshot image.");
                return;
            }
            Transferable transferable = new ImageTransferable(image);
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(transferable, null);
            setStatusBanner("Copied " + entry.fileName + " to clipboard.");
        } catch (Throwable t) {
            LOGGER.warn("Failed to copy screenshot {} to clipboard", entry.fileName, t);
            setStatusBanner("Clipboard copy unavailable on this system.");
        }
    }

    private void deleteSelectedScreenshot() {
        ScreenshotEntry target = selectedEntry;
        if (target == null) {
            return;
        }
        try {
            Files.deleteIfExists(target.path);
            releaseEntryTexture(target);
            entries.remove(target);
            selectedEntry = null;
            confirmDelete = false;
            setStatusBanner("Deleted " + target.fileName + ".");
        } catch (IOException e) {
            LOGGER.error("Failed to delete screenshot {}", target.path, e);
            setStatusBanner("Failed to delete " + target.fileName + ".");
            confirmDelete = false;
        }
    }

    private void setStatusBanner(String message) {
        this.statusBanner = message;
        this.statusBannerTimer = 2.6f;
    }

    private static String truncateText(UiRenderer ui, String font, float size, String text, float maxWidth) {
        if (text == null || ui.measureText(font, size, text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int end = text.length();
        while (end > 0 && ui.measureText(font, size, text.substring(0, end) + ellipsis) > maxWidth) {
            end--;
        }
        return text.substring(0, end) + ellipsis;
    }

    private static int withAlpha(int argb, float alpha01) {
        int a = Math.round(AnimationUtil.clamp(alpha01, 0f, 1f) * 255f);
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    private record ImageTransferable(Image image) implements Transferable {
        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[]{DataFlavor.imageFlavor};
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return DataFlavor.imageFlavor.equals(flavor);
        }

        @Override
        public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
            if (!isDataFlavorSupported(flavor)) {
                throw new UnsupportedFlavorException(flavor);
            }
            return image;
        }
    }
}
