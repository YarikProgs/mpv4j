package net.aros.mpv4j;

import net.aros.mpv4j.raw.LibMpv;
import org.junit.jupiter.api.Test;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.concurrent.atomic.AtomicInteger;

import static net.aros.mpv4j.MpvTestUtil.setParam;
import static net.aros.mpv4j.raw.LibMpv.*;
import static org.junit.jupiter.api.Assertions.*;

class RenderApiTest extends MpvTestBase {

    private static final AtomicInteger UPDATES = new AtomicInteger();

    private static void onUpdate(MemorySegment userdata) {
        UPDATES.incrementAndGet();
    }

    private MemorySegment createSwContext(Arena arena) {
        MemorySegment res = arena.allocate(ValueLayout.ADDRESS);
        int err = LibMpv.mpv_render_context_create(res, ctx, MPV_RENDER_API_TYPE_SW);
        if (err != MPV_ERROR_SUCCESS) return null;
        return res.get(ValueLayout.ADDRESS, 0);
    }

    @Test
    void renderContextCreateSw() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment rc = createSwContext(arena);
            assertNotNull(rc, "mpv_render_context_create(sw) failed");
            LibMpv.mpv_render_context_free(rc);
        }
    }

    @Test
    void renderContextCreateInvalidApiType() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment res = arena.allocate(ValueLayout.ADDRESS);
            assertTrue(LibMpv.mpv_render_context_create(res, ctx, "definitely-not-an-api") < 0);
            assertEquals(0L, res.get(ValueLayout.ADDRESS, 0).address());
        }
    }

    @Test
    void renderContextFreeNull() {
        LibMpv.mpv_render_context_free(MemorySegment.NULL);
    }

    @Test
    void renderSwFrame() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment rc = createSwContext(arena);
            assertNotNull(rc);
            try {
                int w = 320;
                int h = 240;
                long stride = w * 4L;

                MemorySegment frame = arena.allocate(stride * h, 64);
                MemorySegment size = arena.allocateFrom(ValueLayout.JAVA_INT, new int[]{w, h});
                MemorySegment format = arena.allocateFrom("rgb0");
                MemorySegment strideSeg = arena.allocateFrom(ValueLayout.JAVA_LONG, stride);

                MemorySegment params = arena.allocate(MPV_RENDER_PARAM_LAYOUT, 5L);
                setParam(params, 0, MPV_RENDER_PARAM_SW_SIZE, size);
                setParam(params, 1, MPV_RENDER_PARAM_SW_FORMAT, format);
                setParam(params, 2, MPV_RENDER_PARAM_SW_STRIDE, strideSeg);
                setParam(params, 3, MPV_RENDER_PARAM_SW_POINTER, frame);

                assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_render_context_render(rc, params));
            } finally {
                LibMpv.mpv_render_context_free(rc);
            }
        }
    }

    @Test
    void renderSwFrameSkipRendering() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment rc = createSwContext(arena);
            assertNotNull(rc);
            try {
                MemorySegment skip = arena.allocateFrom(ValueLayout.JAVA_INT, 1);
                MemorySegment params = arena.allocate(MPV_RENDER_PARAM_LAYOUT, 2L);
                setParam(params, 0, MPV_RENDER_PARAM_SKIP_RENDERING, skip);
                assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_render_context_render(rc, params));
            } finally {
                LibMpv.mpv_render_context_free(rc);
            }
        }
    }

    @Test
    void renderContextUpdate() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment rc = createSwContext(arena);
            assertNotNull(rc);
            try {
                long flags = LibMpv.mpv_render_context_update(rc);
                assertTrue(flags >= 0);
            } finally {
                LibMpv.mpv_render_context_free(rc);
            }
        }
    }

    @Test
    void renderContextGetInfo() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment rc = createSwContext(arena);
            assertNotNull(rc);
            try {
                MemorySegment info = arena.allocate(MPV_RENDER_FRAME_INFO_LAYOUT);
                MemorySegment param = arena.allocate(MPV_RENDER_PARAM_LAYOUT);
                param.set(ValueLayout.JAVA_INT, 0, MPV_RENDER_PARAM_NEXT_FRAME_INFO);
                param.set(ValueLayout.ADDRESS, 8, info);

                int err = LibMpv.mpv_render_context_get_info(rc, param);
                if (err == MPV_ERROR_SUCCESS) {
                    long flags = info.get(ValueLayout.JAVA_LONG, 0);
                    assertTrue(flags >= 0);
                } else {
                    assertEquals(MPV_ERROR_NOT_IMPLEMENTED, err);
                }
            } finally {
                LibMpv.mpv_render_context_free(rc);
            }
        }
    }

    @Test
    void renderContextSetParameter() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment rc = createSwContext(arena);
            assertNotNull(rc);
            try {
                MemorySegment iccData = arena.allocateFrom(ValueLayout.JAVA_BYTE, new byte[16]);
                MemorySegment ba = arena.allocate(MPV_BYTE_ARRAY_LAYOUT);
                ba.set(ValueLayout.ADDRESS, 0, iccData);
                ba.set(ValueLayout.JAVA_LONG, 8, 16);

                MemorySegment param = arena.allocate(MPV_RENDER_PARAM_LAYOUT);
                param.set(ValueLayout.JAVA_INT, 0, MPV_RENDER_PARAM_ICC_PROFILE);
                param.set(ValueLayout.ADDRESS, 8, ba);

                int err = LibMpv.mpv_render_context_set_parameter(rc, param);
                assertTrue(err < 0, "expected set_parameter(ICC_PROFILE) to fail on sw backend, got " + err);
            } finally {
                LibMpv.mpv_render_context_free(rc);
            }
        }
    }

    @Test
    void renderContextReportSwap() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment rc = createSwContext(arena);
            assertNotNull(rc);
            try {
                LibMpv.mpv_render_context_report_swap(rc);
            } finally {
                LibMpv.mpv_render_context_free(rc);
            }
        }
    }

    @Test
    void renderContextSetUpdateCallback() throws Throwable {
        MethodHandle target = MethodHandles.lookup()
                .findStatic(RenderApiTest.class, "onUpdate",
                        MethodType.methodType(void.class, MemorySegment.class));
        MemorySegment stub = Linker.nativeLinker()
                .upcallStub(target, FunctionDescriptor.ofVoid(ValueLayout.ADDRESS), Arena.global());

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment rc = createSwContext(arena);
            assertNotNull(rc);
            try {
                UPDATES.set(0);
                LibMpv.mpv_render_context_set_update_callback(rc, stub, MemorySegment.NULL);

                long deadline = System.nanoTime() + 3_000_000_000L;
                while (UPDATES.get() == 0 && System.nanoTime() < deadline) {
                    Thread.sleep(50);
                }
                assertTrue(UPDATES.get() > 0, "update callback was never invoked");
            } finally {
                LibMpv.mpv_render_context_set_update_callback(rc, MemorySegment.NULL, MemorySegment.NULL);
                LibMpv.mpv_render_context_free(rc);
            }
        }
    }
}
