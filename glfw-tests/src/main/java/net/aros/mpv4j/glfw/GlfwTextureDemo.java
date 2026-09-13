package net.aros.mpv4j.glfw;

import net.aros.mpv4j.raw.LibMpv;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Files;

import static org.lwjgl.glfw.GLFW.glfwGetProcAddress;

public final class GlfwTextureDemo {
    private static final Linker LINKER = Linker.nativeLinker();

    private static MemorySegment getProcAddress(MemorySegment ctx, MemorySegment name) {
        long addr = glfwGetProcAddress(name.reinterpret(Long.MAX_VALUE).getString(0));
        return addr == 0L ? MemorySegment.NULL : MemorySegment.ofAddress(addr);
    }

    public static void main(String[] args) {
        GlfwDemoShell.Config config = GlfwDemoShell.parseArgs(args);
        if (!Files.exists(config.media())) {
            System.err.println("media not found: " + config.media());
            return;
        }
        GlfwDemoShell.run("mpv4j glfw texture demo (raw api)", config, new RawDemo());
    }

    private static final class RawDemo implements GlfwDemoShell.Demo {
        private MemorySegment mpv;
        private MemorySegment renderContext;
        private Arena arena;
        private MemorySegment fboParams;
        private MemorySegment fboStruct;

        @Override
        public void onSceneReady() {
            mpv = LibMpv.mpv_create();
            LibMpv.mpv_set_option_string(mpv, "vo", "libmpv");
            int err = LibMpv.mpv_initialize(mpv);
            if (err != LibMpv.MPV_ERROR_SUCCESS) {
                throw new IllegalStateException("mpv_initialize(): " + LibMpv.mpv_error_string(err));
            }
            LibMpv.mpv_request_log_messages(mpv, "warn");

            arena = Arena.global();
            MethodHandle getProc = staticHandle();
            MemorySegment procStub = LINKER.upcallStub(getProc,
                    FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS), arena);

            MemorySegment initParams = arena.allocate(LibMpv.MPV_OPENGL_INIT_PARAMS_LAYOUT);
            initParams.set(ValueLayout.ADDRESS, 0, procStub);
            initParams.set(ValueLayout.ADDRESS, 8, MemorySegment.NULL);

            MemorySegment createParams = arena.allocate(LibMpv.MPV_RENDER_PARAM_LAYOUT, 2L);
            createParams.set(ValueLayout.JAVA_INT, 0, LibMpv.MPV_RENDER_PARAM_API_TYPE);
            createParams.set(ValueLayout.ADDRESS, 8, arena.allocateFrom("opengl"));
            createParams.set(ValueLayout.JAVA_INT, 16, LibMpv.MPV_RENDER_PARAM_OPENGL_INIT_PARAMS);
            createParams.set(ValueLayout.ADDRESS, 24, initParams);

            MemorySegment rcRes = arena.allocate(ValueLayout.ADDRESS);
            err = LibMpv.mpv_render_context_create(rcRes, mpv, createParams);
            if (err != LibMpv.MPV_ERROR_SUCCESS) {
                throw new IllegalStateException("mpv_render_context_create(): " + LibMpv.mpv_error_string(err));
            }
            renderContext = rcRes.get(ValueLayout.ADDRESS, 0);

            fboStruct = arena.allocate(LibMpv.MPV_OPENGL_FBO_LAYOUT);
            MemorySegment flipY = arena.allocateFrom(ValueLayout.JAVA_INT, 1);
            fboParams = arena.allocate(LibMpv.MPV_RENDER_PARAM_LAYOUT, 3L);
            fboParams.set(ValueLayout.JAVA_INT, 0, LibMpv.MPV_RENDER_PARAM_OPENGL_FBO);
            fboParams.set(ValueLayout.ADDRESS, 8, fboStruct);
            fboParams.set(ValueLayout.JAVA_INT, 16, LibMpv.MPV_RENDER_PARAM_FLIP_Y);
            fboParams.set(ValueLayout.ADDRESS, 24, flipY);

            err = LibMpv.mpv_command(mpv, "loadfile", "demo.mp4");
            if (err != LibMpv.MPV_ERROR_SUCCESS) {
                throw new IllegalStateException("loadfile: " + LibMpv.mpv_error_string(err));
            }
        }

        @Override
        public void renderMpvFrame(int texture, int width, int height) {
            fboStruct.set(ValueLayout.JAVA_INT, 0, texture);
            fboStruct.set(ValueLayout.JAVA_INT, 4, width);
            fboStruct.set(ValueLayout.JAVA_INT, 8, height);
            fboStruct.set(ValueLayout.JAVA_INT, 12, org.lwjgl.opengl.GL33.GL_RGBA8);
            int err = LibMpv.mpv_render_context_render(renderContext, fboParams);
            if (err != LibMpv.MPV_ERROR_SUCCESS) {
                throw new IllegalStateException("mpv_render_context_render(): " + LibMpv.mpv_error_string(err));
            }
        }

        @Override
        public void onVerifyFrame() {
            MemorySegment timePos = LibMpv.mpv_get_property_string(mpv, "time-pos");
            System.out.printf("time-pos=%s%n",
                    timePos.address() == 0 ? "(null)" : timePos.reinterpret(64).getString(0));
        }

        @Override
        public void close() {
            if (renderContext != null) LibMpv.mpv_render_context_free(renderContext);
            if (mpv != null) LibMpv.mpv_terminate_destroy(mpv);
        }

        private static MethodHandle staticHandle() {
            try {
                return MethodHandles.lookup().findStatic(GlfwTextureDemo.class, "getProcAddress",
                        MethodType.methodType(MemorySegment.class, MemorySegment.class, MemorySegment.class));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
