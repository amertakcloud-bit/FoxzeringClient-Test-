package com.foxzeringc.client.ui.render;

import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

public final class FontManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("Foxzering/FontManager");
    private static final String FONT_BASE_PATH = "/assets/foxzering-client/fonts/";

    public static final String INTER_REGULAR = "inter_regular";
    public static final String INTER_MEDIUM = "inter_medium";
    public static final String INTER_SEMIBOLD = "inter_semibold";
    public static final String MONO_REGULAR = "mono_regular";
    public static final String MONO_MEDIUM = "mono_medium";

    private static final Map<String, ByteBuffer> FONT_BUFFERS = new HashMap<>();
    private static final Map<String, Integer> FONT_HANDLES = new HashMap<>();
    private static boolean initialized = false;

    private FontManager() {
    }

    public static void init(long vg) {
        if (initialized || vg == 0L) {
            return;
        }
        registerFont(vg, INTER_REGULAR, "Inter-Regular.ttf");
        registerFont(vg, INTER_MEDIUM, "Inter-Medium.ttf");
        registerFont(vg, INTER_SEMIBOLD, "Inter-SemiBold.ttf");
        registerFont(vg, MONO_REGULAR, "JetBrainsMono-Regular.ttf");
        registerFont(vg, MONO_MEDIUM, "JetBrainsMono-Medium.ttf");
        initialized = true;
    }

    private static void registerFont(long vg, String name, String fileName) {
        String resourcePath = FONT_BASE_PATH + fileName;
        try (InputStream is = FontManager.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                LOGGER.error("Bundled font resource not found: {}", resourcePath);
                return;
            }
            byte[] bytes = is.readAllBytes();
            ByteBuffer buffer = MemoryUtil.memAlloc(bytes.length);
            buffer.put(bytes).flip();
            FONT_BUFFERS.put(name, buffer);

            int handle = NanoVG.nvgCreateFontMem(vg, name, buffer, false);
            if (handle == -1) {
                LOGGER.error("NanoVG failed to register font '{}' from {}", name, resourcePath);
            } else {
                FONT_HANDLES.put(name, handle);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to read bundled font {}", resourcePath, e);
        }
    }

    public static boolean isInitialized() {
        return initialized;
    }

    public static int getFontHandle(String name) {
        return FONT_HANDLES.getOrDefault(name, -1);
    }

    public static void destroy() {
        for (ByteBuffer buffer : FONT_BUFFERS.values()) {
            MemoryUtil.memFree(buffer);
        }
        FONT_BUFFERS.clear();
        FONT_HANDLES.clear();
        initialized = false;
    }
}
