package net.aros.mpv4j.mpv;

import net.aros.mpv4j.raw.LibMpv;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.ByteBuffer;

/**
 * Must be closed before the owning {@link Mpv} instance.
 */
public final class MpvRenderContext implements AutoCloseable {
    @FunctionalInterface
    public interface OpenGlProcAddressResolver {
        long resolve(String function);
    }

    private static final Linker LINKER = Linker.nativeLinker();
    private static final MethodHandle RESOLVE;
    private static final MethodHandle UPDATE;

    static {
        try {
            RESOLVE = MethodHandles.lookup().findVirtual(MpvRenderContext.class, "resolveProc",
                    MethodType.methodType(MemorySegment.class, MemorySegment.class, MemorySegment.class));
            UPDATE = MethodHandles.lookup().findVirtual(MpvRenderContext.class, "onUpdate",
                    MethodType.methodType(void.class, MemorySegment.class));
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private final Arena arena = Arena.global();
    private final MemorySegment mpvCtx;
    private MemorySegment rc;
    private OpenGlProcAddressResolver resolver;
    private volatile Runnable updateCallback;
    private MemorySegment updateStub;

    private final MemorySegment fboParams;
    private final MemorySegment fboStruct;
    private final MemorySegment flipY;

    private final MemorySegment swParams;
    private final MemorySegment swSize;
    private final MemorySegment swStride;
    private MemorySegment swBuffer;
    private long swBufferBytes;
    private String swFormat;
    private MemorySegment swFormatSeg;

    private MpvRenderContext(Mpv mpv, MemorySegment rc) {
        this.mpvCtx = mpv.raw();
        this.rc = rc;

        fboStruct = arena.allocate(LibMpv.MPV_OPENGL_FBO_LAYOUT);
        flipY = arena.allocateFrom(ValueLayout.JAVA_INT, 0);
        fboParams = arena.allocate(LibMpv.MPV_RENDER_PARAM_LAYOUT, 3L);
        fboParams.set(ValueLayout.JAVA_INT, 0, LibMpv.MPV_RENDER_PARAM_OPENGL_FBO);
        fboParams.set(ValueLayout.ADDRESS, 8, fboStruct);
        fboParams.set(ValueLayout.JAVA_INT, 16, LibMpv.MPV_RENDER_PARAM_FLIP_Y);
        fboParams.set(ValueLayout.ADDRESS, 24, flipY);

        swSize = arena.allocateFrom(ValueLayout.JAVA_INT, new int[2]);
        swStride = arena.allocate(ValueLayout.JAVA_LONG);
        swParams = arena.allocate(LibMpv.MPV_RENDER_PARAM_LAYOUT, 5L);
        swParams.set(ValueLayout.JAVA_INT, 0, LibMpv.MPV_RENDER_PARAM_SW_SIZE);
        swParams.set(ValueLayout.ADDRESS, 8, swSize);
        swParams.set(ValueLayout.JAVA_INT, 16, LibMpv.MPV_RENDER_PARAM_SW_FORMAT);
        swParams.set(ValueLayout.JAVA_INT, 32, LibMpv.MPV_RENDER_PARAM_SW_STRIDE);
        swParams.set(ValueLayout.ADDRESS, 40, swStride);
        swParams.set(ValueLayout.JAVA_INT, 48, LibMpv.MPV_RENDER_PARAM_SW_POINTER);
    }

    public static MpvRenderContext createSoftware(Mpv mpv) {
        MemorySegment res = Arena.global().allocate(ValueLayout.ADDRESS);
        int err = LibMpv.mpv_render_context_create(res, mpv.raw(), LibMpv.MPV_RENDER_API_TYPE_SW);
        if (err != LibMpv.MPV_ERROR_SUCCESS) {
            throw new IllegalStateException("mpv_render_context_create(sw): " + LibMpv.mpv_error_string(err));
        }
        return new MpvRenderContext(mpv, res.get(ValueLayout.ADDRESS, 0));
    }

    public static MpvRenderContext createOpenGL(Mpv mpv, OpenGlProcAddressResolver resolver) {
        return createOpenGL(mpv, resolver, false);
    }

    /**
     * Creates an OpenGL render context, optionally enabling libmpv's advanced
     * render control. Advanced control is required for direct rendering and
     * requires the caller to install an update callback and call updateFlags()
     * after that callback.
     */
    public static MpvRenderContext createOpenGL(Mpv mpv, OpenGlProcAddressResolver resolver,
                                                boolean advancedControl) {
        MemorySegment res = Arena.global().allocate(ValueLayout.ADDRESS);
        MpvRenderContext context = new MpvRenderContext(mpv, MemorySegment.NULL);
        context.resolver = resolver;
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment initParams = arena.allocate(LibMpv.MPV_OPENGL_INIT_PARAMS_LAYOUT);
            initParams.set(ValueLayout.ADDRESS, 0, LINKER.upcallStub(RESOLVE.bindTo(context),
                    FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
                    Arena.global()));
            initParams.set(ValueLayout.ADDRESS, 8, MemorySegment.NULL);

            MemorySegment params = arena.allocate(LibMpv.MPV_RENDER_PARAM_LAYOUT, advancedControl ? 3L : 2L);
            params.set(ValueLayout.JAVA_INT, 0, LibMpv.MPV_RENDER_PARAM_API_TYPE);
            params.set(ValueLayout.ADDRESS, 8, arena.allocateFrom("opengl"));
            params.set(ValueLayout.JAVA_INT, 16, LibMpv.MPV_RENDER_PARAM_OPENGL_INIT_PARAMS);
            params.set(ValueLayout.ADDRESS, 24, initParams);
            if (advancedControl) {
                MemorySegment advanced = arena.allocateFrom(ValueLayout.JAVA_INT, 1);
                params.set(ValueLayout.JAVA_INT, 32, LibMpv.MPV_RENDER_PARAM_ADVANCED_CONTROL);
                params.set(ValueLayout.ADDRESS, 40, advanced);
            }

            int err = LibMpv.mpv_render_context_create(res, mpv.raw(), params);
            if (err != LibMpv.MPV_ERROR_SUCCESS) {
                throw new IllegalStateException("mpv_render_context_create(opengl): " + LibMpv.mpv_error_string(err));
            }
            context.rc = res.get(ValueLayout.ADDRESS, 0);
            return context;
        }
    }

    public long updateFlags() {
        return LibMpv.mpv_render_context_update(rc);
    }

    public void setUpdateCallback(Runnable callback) {
        updateCallback = callback;
        if (callback != null && updateStub == null) {
            updateStub = LINKER.upcallStub(UPDATE.bindTo(this),
                    FunctionDescriptor.ofVoid(ValueLayout.ADDRESS), Arena.global());
        }
        LibMpv.mpv_render_context_set_update_callback(
                rc, callback != null ? updateStub : MemorySegment.NULL, MemorySegment.NULL);
    }

    public MpvFrameInfo getFrameInfo() {
        try (Arena paramArena = Arena.ofConfined()) {
            MemorySegment info = paramArena.allocate(LibMpv.MPV_RENDER_FRAME_INFO_LAYOUT);
            MemorySegment param = paramArena.allocate(LibMpv.MPV_RENDER_PARAM_LAYOUT);
            param.set(ValueLayout.JAVA_INT, 0, LibMpv.MPV_RENDER_PARAM_NEXT_FRAME_INFO);
            param.set(ValueLayout.ADDRESS, 8, info);

            if (LibMpv.mpv_render_context_get_info(rc, param) != LibMpv.MPV_ERROR_SUCCESS) return null;
            long flags = info.get(ValueLayout.JAVA_LONG, 0);
            return new MpvFrameInfo(
                    (flags & LibMpv.MPV_RENDER_FRAME_INFO_PRESENT) != 0,
                    (flags & LibMpv.MPV_RENDER_FRAME_INFO_REDRAW) != 0,
                    (flags & LibMpv.MPV_RENDER_FRAME_INFO_REPEAT) != 0,
                    (flags & LibMpv.MPV_RENDER_FRAME_INFO_BLOCK_VSYNC) != 0,
                    info.get(ValueLayout.JAVA_LONG, 8));
        }
    }

    public MpvError setIccProfile(byte[] data) {
        try (Arena paramArena = Arena.ofConfined()) {
            MemorySegment byteArray = paramArena.allocate(LibMpv.MPV_BYTE_ARRAY_LAYOUT);
            byteArray.set(ValueLayout.ADDRESS, 0, paramArena.allocateFrom(ValueLayout.JAVA_BYTE, data));
            byteArray.set(ValueLayout.JAVA_LONG, 8, data.length);

            MemorySegment param = paramArena.allocate(LibMpv.MPV_RENDER_PARAM_LAYOUT);
            param.set(ValueLayout.JAVA_INT, 0, LibMpv.MPV_RENDER_PARAM_ICC_PROFILE);
            param.set(ValueLayout.ADDRESS, 8, byteArray);
            return MpvError.of(LibMpv.mpv_render_context_set_parameter(rc, param));
        }
    }

    public void reportSwap() {
        LibMpv.mpv_render_context_report_swap(rc);
    }

    public void setFlipY(boolean flip) {
        flipY.set(ValueLayout.JAVA_INT, 0, flip ? 1 : 0);
    }

    public MpvError renderToFbo(int fbo, int width, int height, int internalFormat) {
        fboStruct.set(ValueLayout.JAVA_INT, 0, fbo);
        fboStruct.set(ValueLayout.JAVA_INT, 4, width);
        fboStruct.set(ValueLayout.JAVA_INT, 8, height);
        fboStruct.set(ValueLayout.JAVA_INT, 12, internalFormat);
        return MpvError.of(LibMpv.mpv_render_context_render(rc, fboParams));
    }

    public MpvError renderToFbo(int fbo, int width, int height) {
        return renderToFbo(fbo, width, height, 0);
    }

    public MpvError renderToBuffer(ByteBuffer pixels, int width, int height, int strideBytes, String pixelFormat) {
        if (!pixels.isDirect()) throw new IllegalArgumentException("pixels must be a direct ByteBuffer");
        return renderNative(MemorySegment.ofBuffer(pixels), width, height, strideBytes, pixelFormat);
    }

    public MpvError renderToBuffer(byte[] pixels, int width, int height, int strideBytes, String pixelFormat) {
        long required = (long) strideBytes * height;
        if (swBuffer == null || swBufferBytes < required) {
            swBuffer = arena.allocate(required, 64);
            swBufferBytes = required;
        }
        MemorySegment.copy(pixels, 0, swBuffer, ValueLayout.JAVA_BYTE, 0, pixels.length);
        return renderNative(swBuffer, width, height, strideBytes, pixelFormat);
    }

    @Override
    public void close() {
        LibMpv.mpv_render_context_free(rc);
    }

    private MpvError renderNative(MemorySegment pixels, int width, int height, int strideBytes, String pixelFormat) {
        swSize.set(ValueLayout.JAVA_INT, 0, width);
        swSize.set(ValueLayout.JAVA_INT, 4, height);
        if (!pixelFormat.equals(swFormat)) {
            swFormatSeg = arena.allocateFrom(pixelFormat);
            swParams.set(ValueLayout.ADDRESS, 24, swFormatSeg);
            swFormat = pixelFormat;
        }
        swStride.set(ValueLayout.JAVA_LONG, 0, strideBytes);
        swParams.set(ValueLayout.ADDRESS, 56, pixels);
        return MpvError.of(LibMpv.mpv_render_context_render(rc, swParams));
    }

    private MemorySegment resolveProc(MemorySegment ctx, MemorySegment name) {
        long addr = resolver.resolve(name.reinterpret(Long.MAX_VALUE).getString(0));
        return addr == 0 ? MemorySegment.NULL : MemorySegment.ofAddress(addr);
    }

    private void onUpdate(MemorySegment userData) {
        Runnable callback = updateCallback;
        if (callback != null) callback.run();
    }
}
