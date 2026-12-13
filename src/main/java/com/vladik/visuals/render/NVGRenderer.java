package com.vladik.visuals.render;

import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.vladik.visuals.VladikVisuals;
import com.vladik.visuals.module.impl.misc.Optimization;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public final class NVGRenderer {
    public static final int FONT_REGULAR = 0;
    public static final int FONT_BOLD = 1;

    private static long ctx;
    private static boolean initTried;
    private static boolean inFrame;
    private static boolean loggedInfo;

    private static final int[] fonts = {-1, -1};
    private static final List<ByteBuffer> fontBuffers = new ArrayList<>();

    private static NVGColor colA, colB;
    private static NVGPaint paint;
    private static final float[] textBoundsBuf = new float[4];
    private static final GlState state = new GlState();

    private NVGRenderer() {}

    public static boolean begin() {
        if (inFrame) return true;
        if (initTried && ctx == 0) return false;

        var window = MinecraftClient.getInstance().getWindow();
        int w = window.getFramebufferWidth();
        int h = window.getFramebufferHeight();

        state.save();
        if (!init()) {
            state.restore();
            return false;
        }

        if (!loggedInfo) {
            loggedInfo = true;
            VladikVisuals.LOGGER.info("[NVG] FBO={} viewport={}x{} framebuffer={}x{}",
                    GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING),
                    state.viewport[2], state.viewport[3], w, h);
        }

        GL33.glBindSampler(0, 0);
        GL11.glViewport(0, 0, w, h);
        NanoVG.nvgBeginFrame(ctx, w, h, 1.0f);
        inFrame = true;
        return true;
    }

    public static void end() {
        if (!inFrame) return;
        try {
            NanoVG.nvgEndFrame(ctx);
            if (DEBUG && debugFrames < 5) {
                debugFrames++;
                VladikVisuals.LOGGER.info("[NVG] кадр {} glError={} fbo={}",
                        debugFrames, GL11.glGetError(), GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING));
            }
        } finally {
            inFrame = false;
            state.restore();
        }
    }

    public static void frame(Runnable body) {
        Framebuffer fb = MinecraftClient.getInstance().getFramebuffer();
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "VladikVisuals NanoVG",
                fb.getColorAttachmentView(), OptionalInt.empty(),
                fb.getDepthAttachmentView(), OptionalDouble.empty())) {
            if (begin()) {
                try {
                    body.run();
                } finally {
                    end();
                }
            }
        }
    }

    private static boolean init() {
        if (ctx != 0) return true;
        if (initTried) return false;
        initTried = true;
        try {
            ctx = NanoVGGL3.nvgCreate(NanoVGGL3.NVG_ANTIALIAS);
        } catch (Throwable t) {
            VladikVisuals.LOGGER.error("[NVG] Не вдалося завантажити NanoVG (перевір build.gradle і natives)", t);
            return false;
        }
        if (ctx == 0) {
            VladikVisuals.LOGGER.error("[NVG] nvgCreate повернув 0");
            return false;
        }
        colA = NVGColor.calloc();
        colB = NVGColor.calloc();
        paint = NVGPaint.calloc();

        fonts[FONT_REGULAR] = loadFont("regular", "regular", "C:/Windows/Fonts/segoeui.ttf");
        fonts[FONT_BOLD] = loadFont("bold", "bold", "C:/Windows/Fonts/segoeuib.ttf");
        VladikVisuals.LOGGER.info("[NVG] Ініціалізовано, шрифти: {}", java.util.Arrays.toString(fonts));
        return true;
    }

    private static int loadFont(String name, String keyword, String fallbackFile) {
        byte[] bytes = null;
        try {
            var container = FabricLoader.getInstance().getModContainer("vladikvisuals");
            if (container.isPresent()) {
                var dir = container.get().findPath("assets/vladikvisuals/fonts");
                if (dir.isPresent()) {
                    try (var stream = Files.list(dir.get())) {
                        List<Path> ttf = stream
                                .filter(p -> p.getFileName().toString().toLowerCase().endsWith(".ttf"))
                                .sorted(Comparator.comparingInt(p -> p.getFileName().toString().length()))
                                .toList();
                        VladikVisuals.LOGGER.info("[NVG] Знайдено шрифтів: {}", ttf);
                        for (Path p : ttf) {
                            if (p.getFileName().toString().toLowerCase().contains(keyword)) {
                                bytes = Files.readAllBytes(p);
                                VladikVisuals.LOGGER.info("[NVG] Шрифт {} <- {}", name, p.getFileName());
                                break;
                            }
                        }
                    }
                } else {
                    VladikVisuals.LOGGER.warn("[NVG] Папки assets/vladikvisuals/fonts немає в ресурсах мода");
                }
            }
        } catch (Exception e) {
            VladikVisuals.LOGGER.warn("[NVG] Помилка пошуку шрифтів", e);
        }

        if (bytes == null) {
            try {
                Path p = Path.of(fallbackFile);
                if (Files.exists(p)) {
                    bytes = Files.readAllBytes(p);
                    VladikVisuals.LOGGER.warn("[NVG] Використовую запасний шрифт {}", fallbackFile);
                }
            } catch (IOException ignored) {
            }
        }
        if (bytes == null) {
            VladikVisuals.LOGGER.error("[NVG] Шрифт '{}' не знайдено взагалі", name);
            return -1;
        }
        ByteBuffer buf = MemoryUtil.memAlloc(bytes.length);
        buf.put(bytes);
        buf.flip();
        fontBuffers.add(buf);
        return NanoVG.nvgCreateFontMem(ctx, name, buf, false);
    }

    public static int screenW() { return MinecraftClient.getInstance().getWindow().getFramebufferWidth(); }
    public static int screenH() { return MinecraftClient.getInstance().getWindow().getFramebufferHeight(); }

    public static float scale() { return Math.max(0.5f, screenH() / 1080f); }

    public static boolean isFastVisuals() {
        return Optimization.isFastVisualsActive();
    }

    private static NVGColor col(NVGColor target, int argb) {
        return NanoVG.nvgRGBA((byte) ((argb >> 16) & 0xFF), (byte) ((argb >> 8) & 0xFF),
                (byte) (argb & 0xFF), (byte) ((argb >>> 24) & 0xFF), target);
    }

    public static void alpha(float a) {
        NanoVG.nvgGlobalAlpha(ctx, Math.max(0f, Math.min(1f, a)));
    }

    public static long ctx() { return ctx; }

    public static NVGColor color(int argb) {
        return NanoVG.nvgRGBA((byte) ((argb >> 16) & 0xFF), (byte) ((argb >> 8) & 0xFF),
                (byte) (argb & 0xFF), (byte) ((argb >>> 24) & 0xFF), NVGColor.calloc());
    }

    public static void scissor(float x, float y, float w, float h) {
        NanoVG.nvgScissor(ctx, x, y, w, h);
    }

    public static void resetScissor() {
        NanoVG.nvgResetScissor(ctx);
    }

    public static void roundedRect(float x, float y, float w, float h, float r, int color) {
        NanoVG.nvgBeginPath(ctx);
        NanoVG.nvgRoundedRect(ctx, x, y, w, h, r);
        NanoVG.nvgFillColor(ctx, col(colA, color));
        NanoVG.nvgFill(ctx);
    }

    public static void roundedGradient(float x, float y, float w, float h, float r,
                                       int c1, int c2, float ax, float ay, float bx, float by) {
        NanoVG.nvgBeginPath(ctx);
        NanoVG.nvgRoundedRect(ctx, x, y, w, h, r);
        NanoVG.nvgLinearGradient(ctx, ax, ay, bx, by, col(colA, c1), col(colB, c2), paint);
        NanoVG.nvgFillPaint(ctx, paint);
        NanoVG.nvgFill(ctx);
    }

    public static void roundedGradient(float x, float y, float w, float h, float r, int top, int bottom) {
        roundedGradient(x, y, w, h, r, top, bottom, x, y, x, y + h);
    }

    public static void roundedGradientH(float x, float y, float w, float h, float r, int left, int right) {
        roundedGradient(x, y, w, h, r, left, right, x, y, x + w, y);
    }

    public static void roundedGradientDiag(float x, float y, float w, float h, float r, int c1, int c2) {
        roundedGradient(x, y, w, h, r, c1, c2, x, y, x + w, y + h);
    }

    public static void roundedOutline(float x, float y, float w, float h, float r, float width, int color) {
        float hw = width / 2f;
        NanoVG.nvgBeginPath(ctx);
        NanoVG.nvgRoundedRect(ctx, x + hw, y + hw, w - width, h - width, Math.max(0f, r - hw));
        NanoVG.nvgStrokeWidth(ctx, width);
        NanoVG.nvgStrokeColor(ctx, col(colA, color));
        NanoVG.nvgStroke(ctx);
    }

    private static void boxGlow(float x, float y, float w, float h, float r, float spread, int color) {
        if (isFastVisuals()) return;
        NanoVG.nvgBeginPath(ctx);
        NanoVG.nvgRect(ctx, x - spread, y - spread, w + spread * 2f, h + spread * 2f);
        NanoVG.nvgBoxGradient(ctx, x, y, w, h, r, spread * 2f,
                col(colA, color), col(colB, color & 0x00FFFFFF), paint);
        NanoVG.nvgFillPaint(ctx, paint);
        NanoVG.nvgFill(ctx);
    }

    public static void glow(float x, float y, float w, float h, float r, float spread, int color) {
        boxGlow(x, y, w, h, r, spread, color);
    }

    public static void shadow(float x, float y, float w, float h, float r, float blur, float offsetY, int color) {
        boxGlow(x, y + offsetY, w, h, r, blur, color);
    }

    public static void circle(float cx, float cy, float radius, int color) {
        NanoVG.nvgBeginPath(ctx);
        NanoVG.nvgCircle(ctx, cx, cy, radius);
        NanoVG.nvgFillColor(ctx, col(colA, color));
        NanoVG.nvgFill(ctx);
    }

    public static void panel(float x, float y, float w, float h, float r, float S) {
        shadow(x, y, w, h, r, 18f * S, 5f * S, 0x70000000);
        roundedGradient(x, y, w, h, r, Theme.bgTop(), Theme.bgBottom());
        roundedOutline(x, y, w, h, r, Math.max(1f, S), Theme.outline());
    }

    public static void glass(float x, float y, float w, float h, float r, float S) {
        shadow(x, y, w, h, r, 34f * S, 10f * S, 0x90000000);
        roundedGradient(x, y, w, h, r, Theme.glassTop(), Theme.glassBottom());
        roundedOutline(x, y, w, h, r, Math.max(1f, S), Theme.outline());
    }

    public static void additive(boolean on) {
        NanoVG.nvgGlobalCompositeOperation(ctx, on ? NanoVG.NVG_LIGHTER : NanoVG.NVG_SOURCE_OVER);
    }

    public static void pathBegin() { NanoVG.nvgBeginPath(ctx); }
    public static void pathMove(float x, float y) { NanoVG.nvgMoveTo(ctx, x, y); }
    public static void pathLine(float x, float y) { NanoVG.nvgLineTo(ctx, x, y); }
    public static void pathClose() { NanoVG.nvgClosePath(ctx); }

    public static void pathStroke(float width, int color) {
        NanoVG.nvgLineCap(ctx, NanoVG.NVG_ROUND);
        NanoVG.nvgLineJoin(ctx, NanoVG.NVG_ROUND);
        NanoVG.nvgStrokeWidth(ctx, width);
        NanoVG.nvgStrokeColor(ctx, col(colA, color));
        NanoVG.nvgStroke(ctx);
    }

    public static void pathFill(int color) {
        NanoVG.nvgFillColor(ctx, col(colA, color));
        NanoVG.nvgFill(ctx);
    }

    // Transform methods
    public static void save() { NanoVG.nvgSave(ctx); }
    public static void restore() { NanoVG.nvgRestore(ctx); }
    public static void translate(float x, float y) { NanoVG.nvgTranslate(ctx, x, y); }
    public static void rotate(float rad) { NanoVG.nvgRotate(ctx, rad); }

    public static void radialGlow(float cx, float cy, float radius, int color) {
        if (isFastVisuals()) return;
        NanoVG.nvgBeginPath(ctx);
        NanoVG.nvgCircle(ctx, cx, cy, radius);
        NanoVG.nvgRadialGradient(ctx, cx, cy, 0f, radius, col(colA, color), col(colB, color & 0x00FFFFFF), paint);
        NanoVG.nvgFillPaint(ctx, paint);
        NanoVG.nvgFill(ctx);
    }

    public static void line(float x1, float y1, float x2, float y2, float width, int color) {
        NanoVG.nvgBeginPath(ctx);
        NanoVG.nvgMoveTo(ctx, x1, y1);
        NanoVG.nvgLineTo(ctx, x2, y2);
        pathStroke(width, color);
    }

    public static void vignette(int color, float innerFrac, float alpha) {
        if (isFastVisuals() || alpha <= 0.01f) return;
        int w = screenW(), h = screenH();
        float cx = w / 2f, cy = h / 2f;
        float outer = (float) Math.hypot(cx, cy);
        NanoVG.nvgBeginPath(ctx);
        NanoVG.nvgRect(ctx, 0f, 0f, w, h);
        NanoVG.nvgRadialGradient(ctx, cx, cy, outer * innerFrac, outer,
                col(colA, color & 0x00FFFFFF), col(colB, Render2DUtil.withAlpha(color | 0xFF000000, alpha)), paint);
        NanoVG.nvgFillPaint(ctx, paint);
        NanoVG.nvgFill(ctx);
    }

    private static boolean prepFont(int font, float size, int align) {
        if (font < 0 || font >= fonts.length || fonts[font] < 0) return false;
        NanoVG.nvgFontFaceId(ctx, fonts[font]);
        NanoVG.nvgFontSize(ctx, size);
        NanoVG.nvgTextAlign(ctx, align);
        return true;
    }

    public static void text(int font, float size, String text, float x, float y, int color) {
        if (!prepFont(font, size, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE)) return;
        NanoVG.nvgFillColor(ctx, col(colA, color));
        NanoVG.nvgText(ctx, x, y, text);
    }

    public static void textCentered(int font, float size, String text, float cx, float cy, int color) {
        if (!prepFont(font, size, NanoVG.NVG_ALIGN_CENTER | NanoVG.NVG_ALIGN_MIDDLE)) return;
        NanoVG.nvgFillColor(ctx, col(colA, color));
        NanoVG.nvgText(ctx, cx, cy, text);
    }

    public static void textRight(int font, float size, String text, float rx, float y, int color) {
        if (!prepFont(font, size, NanoVG.NVG_ALIGN_RIGHT | NanoVG.NVG_ALIGN_MIDDLE)) return;
        NanoVG.nvgFillColor(ctx, col(colA, color));
        NanoVG.nvgText(ctx, rx, y, text);
    }

    public static float textWidth(int font, float size, String text) {
        if (!prepFont(font, size, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE)) return 0f;
        NanoVG.nvgTextBounds(ctx, 0f, 0f, text, textBoundsBuf);
        return textBoundsBuf[2] - textBoundsBuf[0];
    }

    public static final boolean DEBUG = false;
    private static int debugFrames;

    public static void debugRawBox() {
        float[] clear = new float[4];
        int[] box = new int[4];
        GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE, clear);
        GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, box);
        state.save();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(40, screenH() - 140, 300, 100);
        GL11.glColorMask(true, true, true, true);
        GL11.glClearColor(1f, 0f, 0f, 1f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        state.restore();
        GL11.glScissor(box[0], box[1], box[2], box[3]);
        GL11.glClearColor(clear[0], clear[1], clear[2], clear[3]);
    }

    public static void debugNvgBox() {
        roundedRect(40, 160, 300, 100, 24, 0xFF22C55E);
        text(FONT_BOLD, 28f, "NanoVG OK", 70, 210, 0xFFFFFFFF);
    }

    private static final class GlState {
        int program, vao, arrayBuf, uboGeneric, uboBound0;
        long uboStart0, uboSize0;
        int activeTex, tex0, sampler0;
        boolean blend, cull, depthTest, scissorTest, stencilTest, depthMask;
        int blendSrcRgb, blendDstRgb, blendSrcA, blendDstA, cullMode, frontFace;
        int stencilMask, stencilFunc, stencilRef, stencilValueMask, stFail, stDpFail, stDpPass;
        final boolean[] colorMask = new boolean[4];
        final int[] viewport = new int[4];
        int unpackAlign, unpackRow, unpackSkipPx, unpackSkipRows;

        void save() {
            program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
            vao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
            arrayBuf = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
            uboGeneric = GL11.glGetInteger(GL31.GL_UNIFORM_BUFFER_BINDING);
            uboBound0 = GL30.glGetIntegeri(GL31.GL_UNIFORM_BUFFER_BINDING, 0);
            uboStart0 = GL32.glGetInteger64i(GL31.GL_UNIFORM_BUFFER_START, 0);
            uboSize0 = GL32.glGetInteger64i(GL31.GL_UNIFORM_BUFFER_SIZE, 0);

            activeTex = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            tex0 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            sampler0 = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING);
            GL13.glActiveTexture(activeTex);

            blend = GL11.glIsEnabled(GL11.GL_BLEND);
            cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
            depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
            scissorTest = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
            stencilTest = GL11.glIsEnabled(GL11.GL_STENCIL_TEST);
            depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);

            blendSrcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
            blendDstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
            blendSrcA = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
            blendDstA = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
            cullMode = GL11.glGetInteger(GL11.GL_CULL_FACE_MODE);
            frontFace = GL11.glGetInteger(GL11.GL_FRONT_FACE);

            stencilMask = GL11.glGetInteger(GL11.GL_STENCIL_WRITEMASK);
            stencilFunc = GL11.glGetInteger(GL11.GL_STENCIL_FUNC);
            stencilRef = GL11.glGetInteger(GL11.GL_STENCIL_REF);
            stencilValueMask = GL11.glGetInteger(GL11.GL_STENCIL_VALUE_MASK);
            stFail = GL11.glGetInteger(GL11.GL_STENCIL_FAIL);
            stDpFail = GL11.glGetInteger(GL11.GL_STENCIL_PASS_DEPTH_FAIL);
            stDpPass = GL11.glGetInteger(GL11.GL_STENCIL_PASS_DEPTH_PASS);

            try (MemoryStack s = MemoryStack.stackPush()) {
                ByteBuffer b = s.malloc(4);
                GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, b);
                for (int i = 0; i < 4; i++) colorMask[i] = b.get(i) != 0;
            }
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);

            unpackAlign = GL11.glGetInteger(GL11.GL_UNPACK_ALIGNMENT);
            unpackRow = GL11.glGetInteger(GL11.GL_UNPACK_ROW_LENGTH);
            unpackSkipPx = GL11.glGetInteger(GL11.GL_UNPACK_SKIP_PIXELS);
            unpackSkipRows = GL11.glGetInteger(GL11.GL_UNPACK_SKIP_ROWS);
        }

        private static void set(int cap, boolean on) {
            if (on) GL11.glEnable(cap); else GL11.glDisable(cap);
        }

        void restore() {
            GL11.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);

            GL20.glUseProgram(program);
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, arrayBuf);
            if (uboBound0 != 0 && uboSize0 > 0) {
                GL30.glBindBufferRange(GL31.GL_UNIFORM_BUFFER, 0, uboBound0, uboStart0, uboSize0);
            } else {
                GL30.glBindBufferBase(GL31.GL_UNIFORM_BUFFER, 0, uboBound0);
            }
            GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, uboGeneric);

            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex0);
            GL33.glBindSampler(0, sampler0);
            GL13.glActiveTexture(activeTex);

            set(GL11.GL_BLEND, blend);
            set(GL11.GL_CULL_FACE, cull);
            set(GL11.GL_DEPTH_TEST, depthTest);
            set(GL11.GL_SCISSOR_TEST, scissorTest);
            set(GL11.GL_STENCIL_TEST, stencilTest);
            GL11.glDepthMask(depthMask);

            GL14.glBlendFuncSeparate(blendSrcRgb, blendDstRgb, blendSrcA, blendDstA);
            GL11.glCullFace(cullMode);
            GL11.glFrontFace(frontFace);

            GL11.glStencilMask(stencilMask);
            GL11.glStencilFunc(stencilFunc, stencilRef, stencilValueMask);
            GL11.glStencilOp(stFail, stDpFail, stDpPass);
            GL11.glColorMask(colorMask[0], colorMask[1], colorMask[2], colorMask[3]);

            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, unpackAlign);
            GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, unpackRow);
            GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, unpackSkipPx);
            GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, unpackSkipRows);
        }
    }
}