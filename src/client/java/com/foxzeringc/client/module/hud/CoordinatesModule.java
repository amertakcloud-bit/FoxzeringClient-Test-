package com.foxzeringc.client.module.hud;

import com.foxzeringc.client.module.HudModule;
import com.foxzeringc.client.module.Setting;
import com.foxzeringc.client.ui.render.FontManager;
import com.foxzeringc.client.ui.render.UiRenderer;
import com.foxzeringc.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

public final class CoordinatesModule extends HudModule {

    private static final float FONT_SIZE = 11.5f;
    private static final float LINE_HEIGHT = 14.0f;
    private static final float CORNER_RADIUS = 4.0f;

    private final Setting.BoolSetting showBiome;
    private final Setting.BoolSetting netherConversion;

    private int cachedX = Integer.MIN_VALUE;
    private int cachedY = Integer.MIN_VALUE;
    private int cachedZ = Integer.MIN_VALUE;
    private ResourceKey<Biome> cachedBiomeKey;
    private ResourceKey<Level> cachedDimension;
    private boolean cachedShowBiome = true;
    private boolean cachedShowNether = false;

    private String cachedCoordLine = "X: 0  Y: 64  Z: 0";
    private String cachedBiomeLine = "Biome: Unknown";
    private String cachedNetherLine = "";
    private float cachedMaxWidth = -1.0f;

    public CoordinatesModule() {
        super("coordinates", "Coordinates", "Displays X, Y, Z coordinates, biome, and Nether/Overworld conversion.");
        setPosition(0.02, 0.45);
        this.showBiome = registerSetting(Setting.bool(
                "show_biome",
                "Show Biome",
                "Display the current biome name",
                true
        ));
        this.netherConversion = registerSetting(Setting.bool(
                "nether_conversion",
                "Nether Conversion",
                "Show equivalent Overworld or Nether X/Z coordinates",
                false
        ));
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, float partialTick) {

    }

    public void renderNanoVg(UiRenderer ui, int screenW, int screenH, float dt) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) {
            return;
        }

        int bx = Mth.floor(client.player.getX());
        int by = Mth.floor(client.player.getY());
        int bz = Mth.floor(client.player.getZ());
        boolean biomeEnabled = showBiome.getValue();
        boolean netherEnabled = netherConversion.getValue();
        ResourceKey<Level> dim = client.level.dimension();

        ResourceKey<Biome> biomeKey = cachedBiomeKey;
        if (biomeEnabled) {
            Holder<Biome> holder = client.level.getBiome(client.player.blockPosition());
            biomeKey = holder.unwrapKey().orElse(null);
        }

        boolean coordsChanged = bx != cachedX || by != cachedY || bz != cachedZ;
        boolean biomeChanged = biomeKey != cachedBiomeKey || biomeEnabled != cachedShowBiome;
        boolean netherChanged = coordsChanged || dim != cachedDimension || netherEnabled != cachedShowNether;

        if (coordsChanged || biomeChanged || netherChanged || cachedMaxWidth < 0.0f) {
            if (coordsChanged || cachedMaxWidth < 0.0f) {
                cachedX = bx;
                cachedY = by;
                cachedZ = bz;
                cachedCoordLine = "X: " + bx + "  Y: " + by + "  Z: " + bz;
            }

            if (biomeChanged || cachedMaxWidth < 0.0f) {
                cachedBiomeKey = biomeKey;
                cachedShowBiome = biomeEnabled;
                if (biomeEnabled) {
                    String formatted = biomeKey != null ? formatBiomeName(biomeKey.identifier().getPath()) : "Unknown";
                    cachedBiomeLine = "Biome: " + formatted;
                } else {
                    cachedBiomeLine = "";
                }
            }

            if (netherChanged || cachedMaxWidth < 0.0f) {
                cachedDimension = dim;
                cachedShowNether = netherEnabled;
                if (netherEnabled) {
                    if (dim == Level.NETHER) {
                        cachedNetherLine = "Overworld: " + (bx * 8) + ", " + (bz * 8);
                    } else if (dim == Level.OVERWORLD) {
                        cachedNetherLine = "Nether: " + Math.floorDiv(bx, 8) + ", " + Math.floorDiv(bz, 8);
                    } else {
                        cachedNetherLine = "";
                    }
                } else {
                    cachedNetherLine = "";
                }
            }

            cachedMaxWidth = measureMaxWidth(ui, cachedCoordLine, cachedBiomeLine, cachedNetherLine);
        }

        drawLines(ui, screenW, screenH, cachedCoordLine, cachedBiomeLine, cachedNetherLine, cachedMaxWidth);
    }

    public void renderPreview(UiRenderer ui, int screenW, int screenH, float dt) {
        String l1 = "X: 128  Y: 64  Z: -256";
        String l2 = showBiome.getValue() ? "Biome: Plains" : "";
        String l3 = netherConversion.getValue() ? "Nether: 16, -32" : "";
        float maxW = measureMaxWidth(ui, l1, l2, l3);
        drawLines(ui, screenW, screenH, l1, l2, l3, maxW);
    }

    private float measureMaxWidth(UiRenderer ui, String l1, String l2, String l3) {
        float w = ui.measureText(FontManager.MONO_MEDIUM, FONT_SIZE, l1);
        if (!l2.isEmpty()) {
            w = Math.max(w, ui.measureText(FontManager.MONO_REGULAR, FONT_SIZE, l2));
        }
        if (!l3.isEmpty()) {
            w = Math.max(w, ui.measureText(FontManager.MONO_REGULAR, FONT_SIZE, l3));
        }
        return w;
    }

    private void drawLines(UiRenderer ui, int screenW, int screenH, String l1, String l2, String l3, float maxW) {
        int lineCount = 1 + (l2.isEmpty() ? 0 : 1) + (l3.isEmpty() ? 0 : 1);
        int pad = getPadding();
        int boxW = Math.max(1, Math.round(maxW) + pad * 2);
        int boxH = Math.max(1, Math.round(lineCount * LINE_HEIGHT) + pad * 2);
        setDimensions(boxW, boxH);

        int rx = getScreenX(screenW);
        int ry = getScreenY(screenH);
        float scale = (float) getScale();

        if (Float.compare(scale, 1.0f) != 0) {
            ui.pushTransform(1.0f, scale, rx, ry);
        }

        int alpha = (int) Math.round(getBackgroundOpacity() * 255.0) & 0xFF;
        if (alpha > 0) {
            int fill = (alpha << 24) | (getBackgroundColor() & 0x00FFFFFF);
            ui.drawRoundedRect(rx, ry, boxW, boxH, CORNER_RADIUS, fill);
        }
        if (isShowBorder()) {
            ui.drawRoundedRectOutline(rx, ry, boxW, boxH, CORNER_RADIUS, 1.0f, Theme.getActive().border());
        }

        float textX = rx + pad;
        float textY = ry + pad + LINE_HEIGHT * 0.5f;
        ui.drawText(FontManager.MONO_MEDIUM, FONT_SIZE, textX, textY, l1, getTextColor(),
                UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);

        int secondaryColor = Theme.getActive().textSecondary();
        if (!l2.isEmpty()) {
            textY += LINE_HEIGHT;
            ui.drawText(FontManager.MONO_REGULAR, FONT_SIZE, textX, textY, l2, secondaryColor,
                    UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        }
        if (!l3.isEmpty()) {
            textY += LINE_HEIGHT;
            ui.drawText(FontManager.MONO_REGULAR, FONT_SIZE, textX, textY, l3, Theme.getActive().accent(),
                    UiRenderer.ALIGN_LEFT | UiRenderer.ALIGN_MIDDLE);
        }

        if (Float.compare(scale, 1.0f) != 0) {
            ui.popTransform();
        }
    }

    private static String formatBiomeName(String path) {
        if (path == null || path.isEmpty()) {
            return "Unknown";
        }
        StringBuilder sb = new StringBuilder(path.length());
        boolean upperNext = true;
        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);
            if (c == '_') {
                sb.append(' ');
                upperNext = true;
            } else if (upperNext) {
                sb.append(Character.toUpperCase(c));
                upperNext = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
