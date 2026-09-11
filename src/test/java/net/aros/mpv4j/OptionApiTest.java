package net.aros.mpv4j;

import net.aros.mpv4j.raw.LibMpv;
import org.junit.jupiter.api.Test;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

import static net.aros.mpv4j.raw.LibMpv.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class OptionApiTest {

    @Test
    void setOptionFlag() {
        MemorySegment probe = LibMpv.mpv_create();
        assertNotNull(probe);
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment flag = arena.allocateFrom(ValueLayout.JAVA_INT, 1);
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_set_option(probe, "pause", MPV_FORMAT_FLAG, flag));

            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_initialize(probe));

            MemorySegment out = arena.allocate(ValueLayout.JAVA_INT);
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_get_property(probe, "pause", MPV_FORMAT_FLAG, out));
            assertEquals(1, out.get(ValueLayout.JAVA_INT, 0));
        } finally {
            LibMpv.mpv_terminate_destroy(probe);
        }
    }

    @Test
    void setOptionString() {
        MemorySegment probe = LibMpv.mpv_create();
        assertNotNull(probe);
        try (Arena arena = Arena.ofConfined()) {
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_set_option_string(probe, "volume", "42"));
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_initialize(probe));

            MemorySegment out = arena.allocate(ValueLayout.JAVA_DOUBLE);
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_get_property(probe, "volume", MPV_FORMAT_DOUBLE, out));
            assertEquals(42.0, out.get(ValueLayout.JAVA_DOUBLE, 0));
        } finally {
            LibMpv.mpv_terminate_destroy(probe);
        }
    }

    @Test
    void setOptionNotFound() {
        MemorySegment probe = LibMpv.mpv_create();
        assertNotNull(probe);
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment flag = arena.allocate(ValueLayout.JAVA_INT, 1);
            assertEquals(MPV_ERROR_OPTION_NOT_FOUND,
                    LibMpv.mpv_set_option(probe, "definitely-not-an-option", MPV_FORMAT_FLAG, flag));
            assertEquals(MPV_ERROR_OPTION_NOT_FOUND,
                    LibMpv.mpv_set_option_string(probe, "definitely-not-an-option", "1"));
        } finally {
            LibMpv.mpv_destroy(probe);
        }
    }

    @Test
    void setOptionWrongFormat() {
        MemorySegment probe = LibMpv.mpv_create();
        assertNotNull(probe);
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment data = arena.allocateFrom(ValueLayout.JAVA_LONG, 1L);
            assertNotEquals(MPV_ERROR_SUCCESS,
                    LibMpv.mpv_set_option(probe, "pause", MPV_FORMAT_INT64, data));
        } finally {
            LibMpv.mpv_destroy(probe);
        }
    }
}
