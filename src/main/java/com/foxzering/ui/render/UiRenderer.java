package com.foxzering.ui.render;

import com.mojang.blaze3d.opengl.GlDevice;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;

public final class UiRenderer {

    public static final int ALIGN_LEFT = NanoVG.NVG_ALIGN_LEFT;
    public static final int ALIGN_CENTER = NanoVG.NVG_ALIGN_CENTER;
    public static final int ALIGN_RIGHT = NanoVG.NVG_ALIGN_RIGHT;
    public static final int ALIGN_TOP = NanoVG.NVG_ALIGN_TOP;
    public static final int ALIGN_MIDDLE = NanoVG.NVG_ALIGN_MIDDLE;
    public static final int ALIGN_BOTTOM = NanoVG.NVG_ALIGN_BOTTOM;
    public static final int ALIGN_BASELINE = NanoVG.NVG_ALIGN_BASELINE;

    private static UiRenderer instance;

    private long vg;
    private boolean inFrame;

    private final NVGColor tempColor = NVGColor.calloc();
    private final float[] textBounds = new float[4];

    private final IntBuffer prevViewport = MemoryUtil.memAllocInt(4);
    private final IntBuffer prevScissorBox = MemoryUtil.memAllocInt(4);
    private final ByteBuffer prevColorMask = MemoryUtil.memAlloc(4);

    private int prevDrawFbo;
    private int prevReadFbo;
    private int prevVao;
    private int prevProgram;
    private int prevArrayBuffer;
    private int prevElementBuffer;
    private int prevPixelUnpackBuffer;
    private int prevActiveTexture;
    private int prevTexture2D;
    private int prevSampler0;
    private int prevUnpackAlignment;
    private int prevUnpackRowLength;
    private int prevUnpackSkipPixels;
    private int prevUnpackSkipRows;
    private boolean prevBlend;
    private int prevBlendSrcRgb;
    private int prevBlendDstRgb;
    private int prevBlendSrcAlpha;
    private int prevBlendDstAlpha;
    private boolean prevCullFace;
    private boolean prevDepthTest;
    private boolean prevStencilTest;
    private int prevStencilWritemask;
    private boolean prevScissorTest;

    private static final String ASSETS = "/assets/foxzeringclient/";
    private final Map<String, Integer> images = new HashMap<>();

    private UiRenderer() {
    }

    public static UiRenderer getInstance() {
        if (instance == null) {
            instance = new UiRenderer();
        }
        return instance;
    }

    private void ensureInitialized() {
        if (vg != 0L) {
            return;
        }
        vg = NanoVGGL3.nvgCreate(NanoVGGL3.NVG_ANTIALIAS);
        if (vg == 0L) {
            throw new IllegalStateException("Failed to create NanoVG GL3 context");
        }
        FontManager.init(vg);
    }

    public void beginFrame(int logicalWidth, int logicalHeight, float pixelRatio) {
        ensureInitialized();
        saveGlState();

        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
        if (target != null && target.getColorTexture() instanceof GlTexture glTex
                && RenderSystem.getDevice() instanceof GlDevice glDevice) {
            int fbo = glTex.getFbo(glDevice.directStateAccess(), null);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL11.glViewport(0, 0, target.width, target.height);
        }

        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        GL33.glBindSampler(0, 0);

        NanoVG.nvgBeginFrame(vg, logicalWidth, logicalHeight, pixelRatio);
        inFrame = true;
    }

    public void endFrame() {
        if (!inFrame) {
            return;
        }
        try {
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
            GL33.glBindSampler(0, 0);
            NanoVG.nvgEndFrame(vg);
        } finally {
            inFrame = false;
            restoreGlState();
        }
    }

    public long getVg() {
        ensureInitialized();
        return vg;
    }

    public void drawRoundedRect(float x, float y, float w, float h, float radius, int argb) {
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRoundedRect(vg, x, y, w, h, radius);
        NanoVG.nvgFillColor(vg, color(argb));
        NanoVG.nvgFill(vg);
    }

    public void drawRoundedRectOutline(float x, float y, float w, float h, float radius, float strokeWidth, int argb) {
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRoundedRect(vg, x, y, w, h, radius);
        NanoVG.nvgStrokeWidth(vg, strokeWidth);
        NanoVG.nvgStrokeColor(vg, color(argb));
        NanoVG.nvgStroke(vg);
    }

    public void drawRect(float x, float y, float w, float h, int argb) {
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRect(vg, x, y, w, h);
        NanoVG.nvgFillColor(vg, color(argb));
        NanoVG.nvgFill(vg);
    }

    public void drawCircle(float cx, float cy, float radius, int argb) {
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgCircle(vg, cx, cy, radius);
        NanoVG.nvgFillColor(vg, color(argb));
        NanoVG.nvgFill(vg);
    }

    public void drawCircleOutline(float cx, float cy, float radius, float strokeWidth, int argb) {
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgCircle(vg, cx, cy, radius);
        NanoVG.nvgStrokeWidth(vg, strokeWidth);
        NanoVG.nvgStrokeColor(vg, color(argb));
        NanoVG.nvgStroke(vg);
    }

    public void drawLine(float x1, float y1, float x2, float y2, float strokeWidth, int argb) {
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgMoveTo(vg, x1, y1);
        NanoVG.nvgLineTo(vg, x2, y2);
        NanoVG.nvgStrokeWidth(vg, strokeWidth);
        NanoVG.nvgStrokeColor(vg, color(argb));
        NanoVG.nvgStroke(vg);
    }

    public void drawText(String font, float size, float x, float y, String text, int argb, int align) {
        if (text == null || text.isEmpty()) {
            return;
        }
        NanoVG.nvgFontFace(vg, font);
        NanoVG.nvgFontSize(vg, size);
        NanoVG.nvgTextAlign(vg, align);
        NanoVG.nvgFillColor(vg, color(argb));
        NanoVG.nvgText(vg, x, y, text);
    }

    public float measureText(String font, float size, String text) {
        if (text == null || text.isEmpty()) {
            return 0.0f;
        }
        ensureInitialized();
        NanoVG.nvgFontFace(vg, font);
        NanoVG.nvgFontSize(vg, size);
        NanoVG.nvgTextAlign(vg, ALIGN_LEFT | ALIGN_TOP);
        return NanoVG.nvgTextBounds(vg, 0.0f, 0.0f, text, textBounds);
    }

    private int image(String name) {
        return images.computeIfAbsent(name, key -> {
            try (InputStream in = UiRenderer.class.getResourceAsStream(ASSETS + key)) {
                if (in == null) {
                    return 0;
                }
                byte[] bytes = in.readAllBytes();
                ByteBuffer data = MemoryUtil.memAlloc(bytes.length);
                try {
                    data.put(bytes).flip();
                    return NanoVG.nvgCreateImageMem(vg, NanoVG.NVG_IMAGE_GENERATE_MIPMAPS, data);
                } finally {
                    MemoryUtil.memFree(data);
                }
            } catch (IOException e) {
                return 0;
            }
        });
    }

    /** Draws a bundled image so that it covers the rectangle, cropping the overflow. */
    public void drawImageCover(String name, float x, float y, float w, float h) {
        int id = image(name);
        if (id == 0) {
            return;
        }
        int[] iw = new int[1];
        int[] ih = new int[1];
        NanoVG.nvgImageSize(vg, id, iw, ih);
        float scale = Math.max(w / iw[0], h / ih[0]);
        float dw = iw[0] * scale;
        float dh = ih[0] * scale;
        try (NVGPaint paint = NVGPaint.calloc()) {
            NanoVG.nvgImagePattern(vg, x + (w - dw) * 0.5f, y + (h - dh) * 0.5f, dw, dh, 0f, id, 1f, paint);
            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgRect(vg, x, y, w, h);
            NanoVG.nvgFillPaint(vg, paint);
            NanoVG.nvgFill(vg);
        }
    }

    public void drawLogo(float x, float y, float size) {
        drawImageCover("icon.png", x, y, size, size);
    }

    public void pushScissor(float x, float y, float w, float h) {
        NanoVG.nvgSave(vg);
        NanoVG.nvgIntersectScissor(vg, x, y, Math.max(0.0f, w), Math.max(0.0f, h));
    }

    public void popScissor() {
        NanoVG.nvgRestore(vg);
    }

    public void pushTransform(float alpha, float scale, float cx, float cy) {
        NanoVG.nvgSave(vg);
        NanoVG.nvgGlobalAlpha(vg, AnimationUtil.clamp(alpha, 0.0f, 1.0f));
        if (Float.compare(scale, 1.0f) != 0) {
            NanoVG.nvgTranslate(vg, cx, cy);
            NanoVG.nvgScale(vg, scale, scale);
            NanoVG.nvgTranslate(vg, -cx, -cy);
        }
    }

    public void popTransform() {
        NanoVG.nvgRestore(vg);
    }

    public NVGColor color(int argb) {
        float a = ((argb >>> 24) & 0xFF) / 255.0f;
        float r = ((argb >>> 16) & 0xFF) / 255.0f;
        float g = ((argb >>> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;
        return NanoVG.nvgRGBAf(r, g, b, a, tempColor);
    }

    private void saveGlState() {
        prevDrawFbo = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        prevReadFbo = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        prevVao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        prevProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        prevArrayBuffer = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        prevElementBuffer = GL11.glGetInteger(GL15.GL_ELEMENT_ARRAY_BUFFER_BINDING);
        prevPixelUnpackBuffer = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);

        prevActiveTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        prevTexture2D = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        prevSampler0 = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING);

        prevUnpackAlignment = GL11.glGetInteger(GL11.GL_UNPACK_ALIGNMENT);
        prevUnpackRowLength = GL11.glGetInteger(GL11.GL_UNPACK_ROW_LENGTH);
        prevUnpackSkipPixels = GL11.glGetInteger(GL11.GL_UNPACK_SKIP_PIXELS);
        prevUnpackSkipRows = GL11.glGetInteger(GL11.GL_UNPACK_SKIP_ROWS);

        prevBlend = GL11.glIsEnabled(GL11.GL_BLEND);
        prevBlendSrcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        prevBlendDstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        prevBlendSrcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        prevBlendDstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);

        prevCullFace = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        prevDepthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        prevStencilTest = GL11.glIsEnabled(GL11.GL_STENCIL_TEST);
        prevStencilWritemask = GL11.glGetInteger(GL11.GL_STENCIL_WRITEMASK);
        prevScissorTest = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);

        prevScissorBox.clear();
        GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, prevScissorBox);

        prevColorMask.clear();
        GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, prevColorMask);

        prevViewport.clear();
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, prevViewport);
    }

    private void restoreGlState() {
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, prevDrawFbo);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, prevReadFbo);
        GL20.glUseProgram(prevProgram);
        GL30.glBindVertexArray(prevVao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, prevArrayBuffer);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, prevElementBuffer);
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, prevPixelUnpackBuffer);

        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, prevTexture2D);
        GL33.glBindSampler(0, prevSampler0);
        GL13.glActiveTexture(prevActiveTexture);

        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, prevUnpackAlignment);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, prevUnpackRowLength);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, prevUnpackSkipPixels);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, prevUnpackSkipRows);

        setGlCap(GL11.GL_BLEND, prevBlend);
        GL14.glBlendFuncSeparate(prevBlendSrcRgb, prevBlendDstRgb, prevBlendSrcAlpha, prevBlendDstAlpha);

        setGlCap(GL11.GL_CULL_FACE, prevCullFace);
        setGlCap(GL11.GL_DEPTH_TEST, prevDepthTest);
        setGlCap(GL11.GL_STENCIL_TEST, prevStencilTest);
        GL11.glStencilMask(prevStencilWritemask);
        setGlCap(GL11.GL_SCISSOR_TEST, prevScissorTest);

        GL11.glScissor(
                prevScissorBox.get(0),
                prevScissorBox.get(1),
                prevScissorBox.get(2),
                prevScissorBox.get(3)
        );
        GL11.glColorMask(
                prevColorMask.get(0) != 0,
                prevColorMask.get(1) != 0,
                prevColorMask.get(2) != 0,
                prevColorMask.get(3) != 0
        );
        GL11.glViewport(
                prevViewport.get(0),
                prevViewport.get(1),
                prevViewport.get(2),
                prevViewport.get(3)
        );
    }

    private static void setGlCap(int cap, boolean enabled) {
        if (enabled) {
            GL11.glEnable(cap);
        } else {
            GL11.glDisable(cap);
        }
    }

    public void destroy() {
        images.clear();
        if (vg != 0L) {
            NanoVGGL3.nvgDelete(vg);
            vg = 0L;
        }
        tempColor.free();
        MemoryUtil.memFree(prevViewport);
        MemoryUtil.memFree(prevScissorBox);
        MemoryUtil.memFree(prevColorMask);
        FontManager.destroy();
    }
}
