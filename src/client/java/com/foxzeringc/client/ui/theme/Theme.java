package com.foxzeringc.client.ui.theme;

import java.util.List;
import java.util.Objects;

public final class Theme {

    public record ThemePreset(
            String id,
            String name,
            int accent,
            int accentHover,
            int accentSubtle,
            int canvas,
            int surface,
            int surfaceElevated,
            int surfacePressed,
            int border,
            int borderHover,
            int textPrimary,
            int textSecondary,
            int textMuted,
            int danger
    ) {
        public ThemePreset {
            Objects.requireNonNull(id, "Theme id must not be null");
            Objects.requireNonNull(name, "Theme name must not be null");
        }
    }

    public static final ThemePreset OBSIDIAN = new ThemePreset(
            "obsidian",
            "Foxzering Obsidian",
            0xFFA3E635,
            0xFFBEF264,
            0x1FA3E635,
            0xFF101510,
            0xFF1B211B,
            0xFF232B23,
            0xFF151A15,
            0xFF303830,
            0xFF424D42,
            0xFFF5F5F5,
            0xFF929A92,
            0xFF5C665C,
            0xFFEF4444
    );

    public static final ThemePreset CARBON_SLATE = new ThemePreset(
            "carbon_slate",
            "Carbon Slate",
            0xFF38BDF8,
            0xFF7DD3FC,
            0x1F38BDF8,
            0xFF0F1117,
            0xFF181B24,
            0xFF212531,
            0xFF13161D,
            0xFF2B303F,
            0xFF3D4559,
            0xFFF1F5F9,
            0xFF94A3B8,
            0xFF64748B,
            0xFFEF4444
    );

    public static final ThemePreset HIGH_CONTRAST = new ThemePreset(
            "high_contrast",
            "High-Contrast",
            0xFFA3E635,
            0xFFD9F99D,
            0x33A3E635,
            0xFF000000,
            0xFF0A0A0A,
            0xFF171717,
            0xFF050505,
            0xFFFFFFFF,
            0xFFA3E635,
            0xFFFFFFFF,
            0xFFE5E5E5,
            0xFFA3A3A3,
            0xFFFF4444
    );

    private static final List<ThemePreset> PRESETS = List.of(OBSIDIAN, CARBON_SLATE, HIGH_CONTRAST);
    private static volatile ThemePreset active = OBSIDIAN;

    private Theme() {
    }

    public static List<ThemePreset> getPresets() {
        return PRESETS;
    }

    public static ThemePreset getActive() {
        return active;
    }

    public static void setActive(ThemePreset preset) {
        active = Objects.requireNonNull(preset, "Active theme preset must not be null");
    }

    public static boolean setActiveById(String id) {
        if (id == null) {
            return false;
        }
        for (ThemePreset preset : PRESETS) {
            if (preset.id().equalsIgnoreCase(id)) {
                active = preset;
                return true;
            }
        }
        return false;
    }

    public static ThemePreset getById(String id) {
        if (id != null) {
            for (ThemePreset preset : PRESETS) {
                if (preset.id().equalsIgnoreCase(id)) {
                    return preset;
                }
            }
        }
        return OBSIDIAN;
    }
}
