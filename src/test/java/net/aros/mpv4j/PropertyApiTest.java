package net.aros.mpv4j;

import net.aros.mpv4j.raw.LibMpv;
import org.junit.jupiter.api.Test;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

import static net.aros.mpv4j.MpvTestUtil.waitForEvent;
import static net.aros.mpv4j.raw.LibMpv.*;
import static org.junit.jupiter.api.Assertions.*;

class PropertyApiTest extends MpvTestBase {

    @Test
    void setGetPropertyFlag() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment value = arena.allocateFrom(ValueLayout.JAVA_INT, 1);
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_set_property(ctx, "pause", MPV_FORMAT_FLAG, value));

            MemorySegment out = arena.allocate(ValueLayout.JAVA_INT);
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_get_property(ctx, "pause", MPV_FORMAT_FLAG, out));
            assertEquals(1, out.get(ValueLayout.JAVA_INT, 0));
        }
    }

    @Test
    void setPropertyStringGetDouble() {
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_set_property_string(ctx, "volume", "77"));

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = arena.allocate(ValueLayout.JAVA_DOUBLE);
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_get_property(ctx, "volume", MPV_FORMAT_DOUBLE, out));
            assertEquals(77.0, out.get(ValueLayout.JAVA_DOUBLE, 0));
        }
    }

    @Test
    void getInt64Property() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = arena.allocate(ValueLayout.JAVA_LONG);
            assertEquals(MPV_ERROR_SUCCESS,
                    LibMpv.mpv_get_property(ctx, "playlist-count", MPV_FORMAT_INT64, out));
            assertEquals(0, out.get(ValueLayout.JAVA_LONG, 0));
        }
    }

    @Test
    void getStringProperty() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = arena.allocate(ValueLayout.ADDRESS);
            assertEquals(MPV_ERROR_SUCCESS,
                    LibMpv.mpv_get_property(ctx, "mpv-version", MPV_FORMAT_STRING, out));
            MemorySegment str = out.get(ValueLayout.ADDRESS, 0);
            assertTrue(MpvTestUtil.str(str).contains("mpv"));
            LibMpv.mpv_free(str);
        }
    }

    @Test
    void getPropertyString() {
        MemorySegment str = LibMpv.mpv_get_property_string(ctx, "mpv-version");
        assertNotNull(str);
        assertTrue(MpvTestUtil.str(str).contains("mpv"));
        LibMpv.mpv_free(str);
    }

    @Test
    void getPropertyStringNotFound() {
        MemorySegment str = LibMpv.mpv_get_property_string(ctx, "definitely-not-a-property");
        assertEquals(0L, str.address());
    }

    @Test
    void getPropertyOsdString() {
        MemorySegment str = LibMpv.mpv_get_property_osd_string(ctx, "pause");
        assertNotNull(str);
        LibMpv.mpv_free(str);
    }

    @Test
    void getPropertyNotFound() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = arena.allocate(ValueLayout.JAVA_INT);
            assertEquals(MPV_ERROR_PROPERTY_NOT_FOUND,
                    LibMpv.mpv_get_property(ctx, "definitely-not-a-property", MPV_FORMAT_FLAG, out));
        }
    }

    @Test
    void delProperty() {
        assertEquals(MPV_ERROR_COMMAND, LibMpv.mpv_del_property(ctx, "user-data/mpv4j"));

        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_set_property_string(ctx, "user-data/mpv4j", "hello"));
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_del_property(ctx, "user-data/mpv4j"));
        assertEquals(MPV_ERROR_COMMAND, LibMpv.mpv_del_property(ctx, "user-data/mpv4j"));
    }

    @Test
    void setPropertyAsync() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment value = arena.allocateFrom(ValueLayout.JAVA_INT, 1);
            assertTrue(LibMpv.mpv_set_property_async(ctx, 555, "pause", MPV_FORMAT_FLAG, value) >= 0);

            MemorySegment event = waitForEvent(ctx, MPV_EVENT_SET_PROPERTY_REPLY, 5);
            assertNotNull(event, "no MPV_EVENT_SET_PROPERTY_REPLY received");
            assertEquals(555, MpvTestUtil.eventReplyUserdata(event));
            assertEquals(MPV_ERROR_SUCCESS, MpvTestUtil.eventError(event));
        }
    }

    @Test
    void getPropertyAsync() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment value = arena.allocateFrom(ValueLayout.JAVA_INT, 1);
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_set_property(ctx, "pause", MPV_FORMAT_FLAG, value));

            assertTrue(LibMpv.mpv_get_property_async(ctx, 556, "pause", MPV_FORMAT_FLAG) >= 0);

            MemorySegment event = waitForEvent(ctx, MPV_EVENT_GET_PROPERTY_REPLY, 5);
            assertNotNull(event, "no MPV_EVENT_GET_PROPERTY_REPLY received");
            assertEquals(556, MpvTestUtil.eventReplyUserdata(event));
            assertEquals(MPV_ERROR_SUCCESS, MpvTestUtil.eventError(event));

            MemorySegment prop = MpvTestUtil.eventData(event);
            assertEquals("pause", MpvTestUtil.propertyName(prop));
            assertEquals(MPV_FORMAT_FLAG, MpvTestUtil.propertyFormat(prop));
            assertEquals(1, MpvTestUtil.propertyData(prop).get(ValueLayout.JAVA_INT, 0));
        }
    }

    @Test
    void observeUnobserveProperty() {
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_observe_property(ctx, 999, "pause", MPV_FORMAT_FLAG));

        MemorySegment event = waitForEvent(ctx, MPV_EVENT_PROPERTY_CHANGE, 5);
        assertNotNull(event, "no initial MPV_EVENT_PROPERTY_CHANGE received");
        assertEquals(999, MpvTestUtil.eventReplyUserdata(event));

        MemorySegment prop = MpvTestUtil.eventData(event);
        assertEquals("pause", MpvTestUtil.propertyName(prop));
        assertEquals(MPV_FORMAT_FLAG, MpvTestUtil.propertyFormat(prop));

        assertTrue(LibMpv.mpv_unobserve_property(ctx, 999) >= 1);
    }

    @Test
    void unobserveUnknownId() {
        assertEquals(0, LibMpv.mpv_unobserve_property(ctx, 123456));
    }
}
