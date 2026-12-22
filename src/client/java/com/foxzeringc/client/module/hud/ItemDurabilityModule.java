package com.foxzeringc.client.module.hud;

import com.foxzeringc.client.module.HudModule;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ItemDurabilityModule extends HudModule {

    public enum DurabilityMode {
        NUMERIC("Numeric"),
        PERCENTAGE("Percentage");

        private final String label;

        DurabilityMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final float FONT_SIZE = 11.0f;
    private static final float LINE_HEIGHT = 14.0f;
    private static final int LOW_COLOR = 0xFFEF4444;

    private static final String PREVIEW_MAIN = "Diamond Sword  1420/1561";
    private static final String PREVIEW_OFF = "Shield  312/336";

    private final Setting.EnumSetting<DurabilityMode> modeSetting;
    private final Setting.BoolSetting showOffhandSetting;
    private final Setting.BoolSetting showItemNameSetting;
    private final Setting.IntSetting lowThresholdSetting;

    private final StringBuilder sb = new StringBuilder(48);

    private Item lastMainItem;
    private int lastMainRemaining = -1;
    private int lastMainMax = -1;
    private boolean mainPresent = false;
    private boolean mainLow = false;
    private String cachedMainLine = "";

    private Item lastOffItem;
    private int lastOffRemaining = -1;
    private int lastOffMax = -1;
    private boolean offPresent = false;
    private boolean offLow = false;
    private String cachedOffLine = "";

    private DurabilityMode lastMode;
    private boolean lastShowName;
    private int lastThreshold;

    public ItemDurabilityModule() {
        super("item_durability", "Item Durability", "Displays held mainhand and offhand item durability");
        setPosition(0.98, 0.70);

        this.modeSetting = registerSetting(Setting.ofEnum(
                "mode", "Mode", "Display durability as numeric or percentage", DurabilityMode.NUMERIC));
        this.showOffhandSetting = registerSetting(Setting.bool(
                "show_offhand", "Show Offhand", "Also display offhand item durability when damageable", true));
        this.showItemNameSetting = registerSetting(Setting.bool(
                "show_item_name", "Show Item Name", "Include item name before durability", true));
        this.lowThresholdSetting = registerSetting(Setting.ofInt(
                "low_threshold", "Low Threshold (%)", "Highlight durability below this percentage in red", 20, 5, 50, 5));

        this.lastMode = modeSetting.getValue();
        this.lastShowName = showItemNameSetting.getValue();
        this.lastThreshold = lowThresholdSetting.getValue();
        setDimensions(140, 22);
    }

    @Override
    public void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null) {
            mainPresent = false;
            offPresent = false;
            return;
        }

        DurabilityMode mode = modeSetting.getValue();
        boolean showName = showItemNameSetting.getValue();
        int threshold = lowThresholdSetting.getValue();
        boolean settingsChanged = (mode != lastMode) || (showName != lastShowName) || (threshold != lastThreshold);
        lastMode = mode;
        lastShowName = showName;
        lastThreshold = threshold;

        ItemStack main = player.getMainHandItem();
        if (main.isEmpty() || !main.isDamageableItem()) {
            mainPresent = false;
            lastMainItem = null;
            lastMainRemaining = -1;
        } else {
            mainPresent = true;
            int max = main.getMaxDamage();
            int remaining = Math.max(0, max - main.getDamageValue());
            if (settingsChanged || main.getItem() != lastMainItem || remaining != lastMainRemaining || max != lastMainMax) {
                lastMainItem = main.getItem();
                lastMainRemaining = remaining;
                lastMainMax = max;
                int pct = max > 0 ? Math.round((remaining * 100.0f) / max) : 0;
                mainLow = pct <= threshold;
                cachedMainLine = formatLine(main, remaining, max, pct, mode, showName);
            }
        }

        ItemStack off = showOffhandSetting.getValue() ? player.getOffhandItem() : ItemStack.EMPTY;
        if (off.isEmpty() || !off.isDamageableItem()) {
            offPresent = false;
            lastOffItem = null;
            lastOffRemaining = -1;
        } else {
            offPresent = true;
            int max = off.getMaxDamage();
            int remaining = Math.max(0, max - off.getDamageValue());
            if (settingsChanged || off.getItem() != lastOffItem || remaining != lastOffRemaining || max != lastOffMax) {
                lastOffItem = off.getItem();
                lastOffRemaining = remaining;
                lastOffMax = max;
                int pct = max > 0 ? Math.round((remaining * 100.0f) / max) : 0;
                offLow = pct <= threshold;
                cachedOffLine = formatLine(off, remaining, max, pct, mode, showName);
            }
        }
    }

    private String formatLine(ItemStack stack, int remaining, int max, int pct,
                              DurabilityMode mode, boolean showName) {
        sb.setLength(0);
        if (showName) {
            sb.append(stack.getHoverName().getString()).append("  ");
        }
        if (mode == DurabilityMode.PERCENTAGE) {
            sb.append(pct).append('%');
        } else {
            sb.append(remaining).append('/').append(max);
        }
        return sb.toString();
    }

    public void renderNanoVg(UiRenderer ui, int screenW, int screenH, float dt) {
        if (Minecraft.getInstance().player == null || (!mainPresent && !offPresent)) {
            return;
        }
        renderRows(ui, screenW, screenH,
                mainPresent ? cachedMainLine : null, mainLow,
                offPresent ? cachedOffLine : null, offLow);
    }

    public void renderPreview(UiRenderer ui, int screenW, int screenH, float dt) {
        if (Minecraft.getInstance().player != null && (mainPresent || offPresent)) {
            renderNanoVg(ui, screenW, screenH, dt);
            return;
        }
        renderRows(ui, screenW, screenH,
                PREVIEW_MAIN, false,
                showOffhandSetting.getValue() ? PREVIEW_OFF : null, false);
    }

    private void renderRows(UiRenderer ui, int screenW, int screenH,
                            String line1, boolean line1Low,
                            String line2, boolean line2Low) {
        int count = (line1 != null ? 1 : 0) + (line2 != null ? 1 : 0);
        if (count == 0) {
            return;
        }

        int pad = getPadding();
        float maxW = 0.0f;
        if (line1 != null) {
            maxW = Math.max(maxW, ui.measureText(FontManager.MONO_REGULAR, FONT_SIZE, line1));
        }
        if (line2 != null) {
            maxW = Math.max(maxW, ui.measureText(FontManager.MONO_REGULAR, FONT_SIZE, line2));
        }

        int baseW = Math.max(64, Math.round(maxW) + pad * 2);
        int baseH = Math.max(18, Math.round(count * LINE_HEIGHT) + pad * 2);
        setDimensions(baseW, baseH);

        float x = getScreenX(screenW);
        float y = getScreenY(screenH);
        float scale = (float) getScale();

        if (Float.compare(scale, 1.0f) != 0) {
            ui.pushTransform(1.0f, scale, x, y);
        }

        int alpha = (int) Math.round(getBackgroundOpacity() * 255.0) & 0xFF;
        if (alpha > 0) {
            int fill = (alpha << 24) | (getBackgroundColor() & 0x00FFFFFF);
            ui.drawRoundedRect(x, y, baseW, baseH, 4.0f, fill);
        }
        if (isShowBorder()) {
            ui.drawRoundedRectOutline(x, y, baseW, baseH, 4.0f, 1.0f, Theme.getActive().border());
        }

        float rowY = y + pad + LINE_HEIGHT * 0.5f;
        int defaultColor = getTextColor();
        if (line1 != null) {
            ui.drawText(FontManager.MONO_REGULAR, FONT_SIZE, x + pad, rowY,
                    line1, line1Low ? LOW_COLOR : defaultColor, UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
            rowY += LINE_HEIGHT;
        }
        if (line2 != null) {
            ui.drawText(FontManager.MONO_REGULAR, FONT_SIZE, x + pad, rowY,
                    line2, line2Low ? LOW_COLOR : defaultColor, UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        }

        if (Float.compare(scale, 1.0f) != 0) {
            ui.popTransform();
        }
    }
}
