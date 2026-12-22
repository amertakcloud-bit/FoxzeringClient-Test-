package com.foxzeringc.client.module.hud;

import com.foxzeringc.client.module.HudModule;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class ArmorModule extends HudModule {

    public enum DurabilityMode {
        PERCENTAGE("Percentage"),
        NUMERIC("Numeric");

        private final String label;

        DurabilityMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private static final String[] SLOT_PREFIXES = {"HELM", "CHST", "LEGS", "BOOT"};
    private static final String[] PREVIEW_LINES = {
            "HELM  92%",
            "CHST  85%",
            "LEGS  21%",
            "BOOT  100%"
    };
    private static final boolean[] PREVIEW_LOW = {false, false, true, false};

    private static final float FONT_SIZE = 11.0f;
    private static final float LINE_HEIGHT = 14.0f;
    private static final int LOW_COLOR = 0xFFEF4444;

    private final Setting.EnumSetting<DurabilityMode> modeSetting;
    private final Setting.IntSetting lowThresholdSetting;
    private final Setting.BoolSetting showEmptySetting;

    private final int[] lastRemaining = {-1, -1, -1, -1};
    private final int[] lastMax = {-1, -1, -1, -1};
    private final boolean[] slotPresent = new boolean[4];
    private final boolean[] slotLow = new boolean[4];
    private final String[] cachedLines = {"", "", "", ""};
    private final StringBuilder sb = new StringBuilder(24);

    private DurabilityMode lastMode;
    private int lastThreshold = -1;
    private int activeCount = 0;

    public ArmorModule() {
        super("armor", "Armor", "Displays equipped armor durability");
        setPosition(0.02, 0.70);

        this.modeSetting = registerSetting(Setting.ofEnum(
                "mode", "Mode", "Display durability as percentage or numeric", DurabilityMode.PERCENTAGE));
        this.lowThresholdSetting = registerSetting(Setting.ofInt(
                "low_threshold", "Low Threshold (%)", "Highlight durability below this percentage in red", 25, 5, 50, 5));
        this.showEmptySetting = registerSetting(Setting.bool(
                "show_empty_slots", "Show Empty Slots", "Display slots with no equipped armor", false));

        this.lastMode = modeSetting.getValue();
        this.lastThreshold = lowThresholdSetting.getValue();
        setDimensions(96, 64);
    }

    @Override
    public void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null) {
            activeCount = 0;
            return;
        }

        DurabilityMode mode = modeSetting.getValue();
        int threshold = lowThresholdSetting.getValue();
        boolean showEmpty = showEmptySetting.getValue();
        boolean settingsChanged = (mode != lastMode) || (threshold != lastThreshold);
        lastMode = mode;
        lastThreshold = threshold;

        int count = 0;
        for (int i = 0; i < 4; i++) {
            ItemStack stack = player.getItemBySlot(ARMOR_SLOTS[i]);
            if (stack.isEmpty() || !stack.isDamageableItem()) {
                slotPresent[i] = showEmpty;
                if (showEmpty) {
                    if (lastRemaining[i] != -2 || settingsChanged) {
                        lastRemaining[i] = -2;
                        lastMax[i] = -2;
                        slotLow[i] = false;
                        sb.setLength(0);
                        sb.append(SLOT_PREFIXES[i]).append("  ---");
                        cachedLines[i] = sb.toString();
                    }
                    count++;
                } else {
                    lastRemaining[i] = -1;
                    lastMax[i] = -1;
                }
                continue;
            }

            slotPresent[i] = true;
            count++;
            int max = stack.getMaxDamage();
            int remaining = Math.max(0, max - stack.getDamageValue());

            if (remaining != lastRemaining[i] || max != lastMax[i] || settingsChanged) {
                lastRemaining[i] = remaining;
                lastMax[i] = max;
                int pct = max > 0 ? Math.round((remaining * 100.0f) / max) : 0;
                slotLow[i] = pct <= threshold;

                sb.setLength(0);
                sb.append(SLOT_PREFIXES[i]).append("  ");
                if (mode == DurabilityMode.PERCENTAGE) {
                    sb.append(pct).append('%');
                } else {
                    sb.append(remaining).append('/').append(max);
                }
                cachedLines[i] = sb.toString();
            }
        }
        activeCount = count;
    }

    public void renderNanoVg(UiRenderer ui, int screenW, int screenH, float dt) {
        if (Minecraft.getInstance().player == null || activeCount == 0) {
            return;
        }
        renderLines(ui, screenW, screenH, cachedLines, slotPresent, slotLow, activeCount);
    }

    public void renderPreview(UiRenderer ui, int screenW, int screenH, float dt) {
        if (Minecraft.getInstance().player != null && activeCount > 0) {
            renderLines(ui, screenW, screenH, cachedLines, slotPresent, slotLow, activeCount);
            return;
        }
        renderLines(ui, screenW, screenH, PREVIEW_LINES, null, PREVIEW_LOW, PREVIEW_LINES.length);
    }

    private void renderLines(UiRenderer ui, int screenW, int screenH,
                             String[] lines, boolean[] present, boolean[] lowFlags, int count) {
        int pad = getPadding();
        float maxTextW = 0.0f;
        for (int i = 0; i < lines.length; i++) {
            if (present != null && !present[i]) {
                continue;
            }
            float w = ui.measureText(FontManager.MONO_REGULAR, FONT_SIZE, lines[i]);
            if (w > maxTextW) {
                maxTextW = w;
            }
        }

        int baseW = Math.max(64, Math.round(maxTextW) + pad * 2);
        int baseH = Math.max(16, Math.round(count * LINE_HEIGHT) + pad * 2);
        setDimensions(baseW, baseH);

        float x = getScreenX(screenW);
        float y = getScreenY(screenH);
        float scale = (float) getScale();

        if (Float.compare(scale, 1.0f) != 0) {
            ui.pushTransform(1.0f, scale, x, y);
        }

        drawFlatBox(ui, x, y, baseW, baseH);

        float lineY = y + pad + LINE_HEIGHT * 0.5f;
        int defaultColor = getTextColor();
        for (int i = 0; i < lines.length; i++) {
            if (present != null && !present[i]) {
                continue;
            }
            int color = lowFlags[i] ? LOW_COLOR : defaultColor;
            ui.drawText(FontManager.MONO_REGULAR, FONT_SIZE, x + pad, lineY,
                    lines[i], color, UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
            lineY += LINE_HEIGHT;
        }

        if (Float.compare(scale, 1.0f) != 0) {
            ui.popTransform();
        }
    }

    private void drawFlatBox(UiRenderer ui, float x, float y, float w, float h) {
        int alpha = (int) Math.round(getBackgroundOpacity() * 255.0) & 0xFF;
        if (alpha > 0) {
            int fill = (alpha << 24) | (getBackgroundColor() & 0x00FFFFFF);
            ui.drawRoundedRect(x, y, w, h, 4.0f, fill);
        }
        if (isShowBorder()) {
            ui.drawRoundedRectOutline(x, y, w, h, 4.0f, 1.0f, Theme.getActive().border());
        }
    }
}
