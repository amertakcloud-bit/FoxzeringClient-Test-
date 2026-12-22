package com.foxzeringc.client.module.hud;

import com.foxzeringc.client.module.HudModule;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;

import java.util.Calendar;

public class ClockModule extends HudModule {

    public enum TimeSource {
        SYSTEM("System"),
        WORLD("World");

        private final String label;

        TimeSource(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final float FONT_SIZE = 12.0f;

    private final Setting.EnumSetting<TimeSource> sourceSetting;
    private final Setting.BoolSetting format24hSetting;

    private final Calendar calendar = Calendar.getInstance();
    private final StringBuilder sb = new StringBuilder(16);

    private int tickCounter = 0;
    private int lastHour = -1;
    private int lastMinute = -1;
    private TimeSource lastSource;
    private boolean last24h;
    private String cachedText = "12:00";

    public ClockModule() {
        super("clock", "Clock", "Displays local system time or in-game world time");
        setPosition(0.98, 0.02);

        this.sourceSetting = registerSetting(Setting.ofEnum(
                "source", "Source", "Show local system clock or in-game world time", TimeSource.SYSTEM));
        this.format24hSetting = registerSetting(Setting.bool(
                "format_24h", "24-Hour Format", "Use 24-hour clock instead of 12-hour AM/PM", true));

        this.lastSource = sourceSetting.getValue();
        this.last24h = format24hSetting.getValue();
        refreshSystemTime(true);
        setDimensions(64, 20);
    }

    @Override
    public void tick(Minecraft client) {
        TimeSource source = sourceSetting.getValue();
        boolean use24h = format24hSetting.getValue();
        boolean settingsChanged = (source != lastSource) || (use24h != last24h);
        lastSource = source;
        last24h = use24h;

        if (source == TimeSource.WORLD) {
            if (client.level == null) {
                if (settingsChanged || lastHour != -2) {
                    lastHour = -2;
                    lastMinute = -2;
                    cachedText = "--:--";
                }
                return;
            }
            long dayTicks = client.level.getOverworldClockTime() % 24000L;
            if (dayTicks < 0L) {
                dayTicks += 24000L;
            }
            int totalMinutes = (int) (((dayTicks + 6000L) % 24000L) * 1440L / 24000L);
            int hour24 = (totalMinutes / 60) % 24;
            int minute = totalMinutes % 60;
            if (settingsChanged || hour24 != lastHour || minute != lastMinute) {
                lastHour = hour24;
                lastMinute = minute;
                formatTime(hour24, minute, use24h);
            }
        } else {
            if (settingsChanged || (tickCounter++ % 10 == 0)) {
                refreshSystemTime(settingsChanged);
            }
        }
    }

    private void refreshSystemTime(boolean force) {
        calendar.setTimeInMillis(System.currentTimeMillis());
        int hour24 = calendar.get(Calendar.HOUR_OF_DAY);
        int minute = calendar.get(Calendar.MINUTE);
        boolean use24h = format24hSetting.getValue();
        if (force || hour24 != lastHour || minute != lastMinute) {
            lastHour = hour24;
            lastMinute = minute;
            formatTime(hour24, minute, use24h);
        }
    }

    private void formatTime(int hour24, int minute, boolean use24h) {
        sb.setLength(0);
        if (use24h) {
            if (hour24 < 10) {
                sb.append('0');
            }
            sb.append(hour24).append(':');
            if (minute < 10) {
                sb.append('0');
            }
            sb.append(minute);
        } else {
            boolean pm = hour24 >= 12;
            int hour12 = hour24 % 12;
            if (hour12 == 0) {
                hour12 = 12;
            }
            if (hour12 < 10) {
                sb.append('0');
            }
            sb.append(hour12).append(':');
            if (minute < 10) {
                sb.append('0');
            }
            sb.append(minute).append(pm ? " PM" : " AM");
        }
        cachedText = sb.toString();
    }

    public void renderNanoVg(UiRenderer ui, int screenW, int screenH, float dt) {
        renderClock(ui, screenW, screenH);
    }

    public void renderPreview(UiRenderer ui, int screenW, int screenH, float dt) {
        renderClock(ui, screenW, screenH);
    }

    private void renderClock(UiRenderer ui, int screenW, int screenH) {
        int pad = getPadding();
        float textW = ui.measureText(FontManager.MONO_MEDIUM, FONT_SIZE, cachedText);
        int baseW = Math.max(48, Math.round(textW) + pad * 2);
        int baseH = Math.round(FONT_SIZE) + pad * 2;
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

        ui.drawText(FontManager.MONO_MEDIUM, FONT_SIZE, x + pad, y + baseH * 0.5f,
                cachedText, getTextColor(), UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        if (Float.compare(scale, 1.0f) != 0) {
            ui.popTransform();
        }
    }
}
