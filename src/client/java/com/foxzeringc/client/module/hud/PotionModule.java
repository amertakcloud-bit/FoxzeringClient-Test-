package com.foxzeringc.client.module.hud;

import com.foxzeringc.client.module.HudModule;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.Collection;

public class PotionModule extends HudModule {

    public enum DisplayMode {
        COMPACT("Compact"),
        DETAILED("Detailed");

        private final String label;

        DisplayMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final int MAX_EFFECTS = 16;
    private static final float FONT_SIZE = 11.0f;
    private static final float LINE_HEIGHT = 15.0f;
    private static final String[] ROMAN_NUMERALS = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private static final String[] PREVIEW_NAMES = {"Speed II", "Regeneration I"};
    private static final String[] PREVIEW_TIMES = {"2:15", "0:32"};
    private static final int[] PREVIEW_COLORS = {0xFF38BDF8, 0xFFF472B6};

    private final Setting.EnumSetting<DisplayMode> modeSetting;
    private final Setting.BoolSetting romanSetting;

    private final String[] cachedNames = new String[MAX_EFFECTS];
    private final String[] cachedTimes = new String[MAX_EFFECTS];
    private final String[] cachedCompact = new String[MAX_EFFECTS];
    private final int[] cachedColors = new int[MAX_EFFECTS];
    private final int[] lastSeconds = new int[MAX_EFFECTS];
    private final int[] lastAmplifiers = new int[MAX_EFFECTS];
    private final String[] lastRawNames = new String[MAX_EFFECTS];
    private final StringBuilder sb = new StringBuilder(32);

    private int activeCount = 0;
    private boolean lastRoman = true;

    public PotionModule() {
        super("potion", "Potion Effects", "Displays active status effects and durations");
        setPosition(0.02, 0.35);

        this.modeSetting = registerSetting(Setting.ofEnum(
                "mode", "Mode", "Compact single-column or detailed split layout", DisplayMode.DETAILED));
        this.romanSetting = registerSetting(Setting.bool(
                "roman_numerals", "Roman Numerals", "Use Roman numerals for effect amplifiers", true));

        for (int i = 0; i < MAX_EFFECTS; i++) {
            lastSeconds[i] = Integer.MIN_VALUE;
            lastAmplifiers[i] = Integer.MIN_VALUE;
            cachedNames[i] = "";
            cachedTimes[i] = "";
            cachedCompact[i] = "";
        }
        setDimensions(120, 38);
    }

    @Override
    public void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null) {
            activeCount = 0;
            return;
        }

        Collection<MobEffectInstance> effects = player.getActiveEffects();
        if (effects.isEmpty()) {
            activeCount = 0;
            return;
        }

        boolean useRoman = romanSetting.getValue();
        boolean romanChanged = (useRoman != lastRoman);
        lastRoman = useRoman;

        int idx = 0;
        for (MobEffectInstance inst : effects) {
            if (idx >= MAX_EFFECTS) {
                break;
            }
            MobEffect effect = inst.getEffect().value();
            String rawName = effect.getDisplayName().getString();
            int amp = inst.getAmplifier();
            int sec = inst.isInfiniteDuration() ? -1 : Math.max(0, inst.getDuration() / 20);
            int color = 0xFF000000 | (effect.getColor() & 0x00FFFFFF);

            boolean nameDirty = romanChanged || amp != lastAmplifiers[idx] || !rawName.equals(lastRawNames[idx]);
            boolean timeDirty = (sec != lastSeconds[idx]);

            if (nameDirty) {
                lastRawNames[idx] = rawName;
                lastAmplifiers[idx] = amp;
                sb.setLength(0);
                sb.append(rawName);
                if (amp >= 0) {
                    sb.append(' ');
                    appendAmplifier(sb, amp, useRoman);
                }
                cachedNames[idx] = sb.toString();
            }

            if (timeDirty) {
                lastSeconds[idx] = sec;
                if (sec < 0) {
                    cachedTimes[idx] = "INF";
                } else {
                    int mins = sec / 60;
                    int remSec = sec % 60;
                    sb.setLength(0);
                    sb.append(mins).append(':');
                    if (remSec < 10) {
                        sb.append('0');
                    }
                    sb.append(remSec);
                    cachedTimes[idx] = sb.toString();
                }
            }

            if (nameDirty || timeDirty) {
                sb.setLength(0);
                sb.append(cachedNames[idx]).append("  ").append(cachedTimes[idx]);
                cachedCompact[idx] = sb.toString();
            }

            cachedColors[idx] = color;
            idx++;
        }
        activeCount = idx;
    }

    public void renderNanoVg(UiRenderer ui, int screenW, int screenH, float dt) {
        if (Minecraft.getInstance().player == null || activeCount == 0) {
            return;
        }
        renderEffects(ui, screenW, screenH, cachedNames, cachedTimes, cachedCompact, cachedColors, activeCount);
    }

    public void renderPreview(UiRenderer ui, int screenW, int screenH, float dt) {
        if (Minecraft.getInstance().player != null && activeCount > 0) {
            renderEffects(ui, screenW, screenH, cachedNames, cachedTimes, cachedCompact, cachedColors, activeCount);
            return;
        }
        renderEffects(ui, screenW, screenH, PREVIEW_NAMES, PREVIEW_TIMES, null, PREVIEW_COLORS, PREVIEW_NAMES.length);
    }

    private void renderEffects(UiRenderer ui, int screenW, int screenH,
                               String[] names, String[] times, String[] compact, int[] colors, int count) {
        int pad = getPadding();
        boolean detailed = modeSetting.getValue() == DisplayMode.DETAILED;
        float maxW = 0.0f;

        if (detailed) {
            for (int i = 0; i < count; i++) {
                float nw = ui.measureText(FontManager.INTER_MEDIUM, FONT_SIZE, names[i]);
                float tw = ui.measureText(FontManager.MONO_REGULAR, FONT_SIZE, times[i]);
                float rowW = 10.0f + nw + 12.0f + tw;
                if (rowW > maxW) {
                    maxW = rowW;
                }
            }
        } else {
            for (int i = 0; i < count; i++) {
                float w = (compact != null)
                        ? ui.measureText(FontManager.INTER_REGULAR, FONT_SIZE, compact[i])
                        : ui.measureText(FontManager.INTER_REGULAR, FONT_SIZE, names[i]) + 10.0f
                        + ui.measureText(FontManager.MONO_REGULAR, FONT_SIZE, times[i]);
                if (w > maxW) {
                    maxW = w;
                }
            }
        }

        int baseW = Math.max(80, Math.round(maxW) + pad * 2);
        int baseH = Math.max(20, Math.round(count * LINE_HEIGHT) + pad * 2);
        setDimensions(baseW, baseH);

        float x = getScreenX(screenW);
        float y = getScreenY(screenH);
        float scale = (float) getScale();

        if (Float.compare(scale, 1.0f) != 0) {
            ui.pushTransform(1.0f, scale, x, y);
        }

        drawFlatBox(ui, x, y, baseW, baseH);

        float rowY = y + pad + LINE_HEIGHT * 0.5f;
        int textColor = getTextColor();
        int secondaryColor = Theme.getActive().textSecondary();

        for (int i = 0; i < count; i++) {
            if (detailed) {
                ui.drawCircle(x + pad + 3.0f, rowY, 3.0f, colors[i]);
                ui.drawText(FontManager.INTER_MEDIUM, FONT_SIZE, x + pad + 10.0f, rowY,
                        names[i], textColor, UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
                ui.drawText(FontManager.MONO_REGULAR, FONT_SIZE, x + baseW - pad, rowY,
                        times[i], secondaryColor, UiRenderer.ALIGN_RIGHT | UiRenderer.ALIGN_MIDDLE);
            } else {
                if (compact != null) {
                    ui.drawText(FontManager.INTER_REGULAR, FONT_SIZE, x + pad, rowY,
                            compact[i], textColor, UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
                } else {
                    ui.drawText(FontManager.INTER_REGULAR, FONT_SIZE, x + pad, rowY,
                            names[i], textColor, UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
                    ui.drawText(FontManager.MONO_REGULAR, FONT_SIZE, x + baseW - pad, rowY,
                            times[i], secondaryColor, UiRenderer.ALIGN_RIGHT | UiRenderer.ALIGN_MIDDLE);
                }
            }
            rowY += LINE_HEIGHT;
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

    private static void appendAmplifier(StringBuilder out, int amplifier, boolean roman) {
        if (roman && amplifier >= 0 && amplifier < ROMAN_NUMERALS.length) {
            out.append(ROMAN_NUMERALS[amplifier]);
        } else {
            out.append(amplifier + 1);
        }
    }
}
