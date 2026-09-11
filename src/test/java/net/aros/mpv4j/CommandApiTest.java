package net.aros.mpv4j;

import net.aros.mpv4j.raw.LibMpv;
import org.junit.jupiter.api.Test;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

import static net.aros.mpv4j.MpvTestUtil.waitForEvent;
import static net.aros.mpv4j.raw.LibMpv.*;
import static org.junit.jupiter.api.Assertions.*;

class CommandApiTest extends MpvTestBase {

    private double getVolumeDouble(Arena arena) {
        MemorySegment out = arena.allocate(ValueLayout.JAVA_DOUBLE);
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_get_property(ctx, "volume", MPV_FORMAT_DOUBLE, out));
        return out.get(ValueLayout.JAVA_DOUBLE, 0);
    }

    @Test
    void command() {
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_command(ctx, "set", "pause", "yes"));

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = arena.allocate(ValueLayout.JAVA_INT);
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_get_property(ctx, "pause", MPV_FORMAT_FLAG, out));
            assertEquals(1, out.get(ValueLayout.JAVA_INT, 0));
        }
    }

    @Test
    void commandUnknown() {
        assertTrue(LibMpv.mpv_command(ctx, "definitely-not-a-command") < 0);
    }

    @Test
    void commandString() {
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_command_string(ctx, "set volume 44"));

        try (Arena arena = Arena.ofConfined()) {
            assertEquals(44.0, getVolumeDouble(arena));
        }
    }

    @Test
    void commandStringInvalid() {
        assertTrue(LibMpv.mpv_command_string(ctx, "definitely-not-a-command arg") < 0);
    }

    @Test
    void commandNode() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment args = MpvTestUtil.nodeStringArray(arena, "set", "volume", "55");
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_command_node(ctx, args, MemorySegment.NULL));
            assertEquals(55.0, getVolumeDouble(arena));
        }
    }

    @Test
    void commandNodeInvalid() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment args = MpvTestUtil.nodeStringArray(arena, "definitely-not-a-command");
            assertTrue(LibMpv.mpv_command_node(ctx, args, MemorySegment.NULL) < 0);
        }
    }

    @Test
    void commandRet() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = arena.allocate(LibMpv.MPV_NODE_LAYOUT);
            assertEquals(MPV_ERROR_SUCCESS,
                    LibMpv.mpv_command_ret(ctx, new String[]{"set", "volume", "58"}, result));
            assertEquals(MPV_FORMAT_NONE, result.get(ValueLayout.JAVA_INT, MpvTestUtil.NODE_FORMAT));
            assertEquals(58.0, getVolumeDouble(arena));
            LibMpv.mpv_free_node_contents(result);
        }
    }

    @Test
    void commandRetInvalid() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = arena.allocate(LibMpv.MPV_NODE_LAYOUT);
            assertTrue(LibMpv.mpv_command_ret(ctx, new String[]{"definitely-not-a-command"}, result) < 0);
        }
    }

    @Test
    void commandAsync() {
        assertTrue(LibMpv.mpv_command_async(ctx, 777, "set", "volume", "66") >= 0);

        MemorySegment event = waitForEvent(ctx, MPV_EVENT_COMMAND_REPLY, 5);
        assertNotNull(event, "no MPV_EVENT_COMMAND_REPLY received");
        assertEquals(777, MpvTestUtil.eventReplyUserdata(event));
        assertEquals(MPV_ERROR_SUCCESS, MpvTestUtil.eventError(event));

        try (Arena arena = Arena.ofConfined()) {
            assertEquals(66.0, getVolumeDouble(arena));
        }
    }

    @Test
    void commandNodeAsync() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment args = MpvTestUtil.nodeStringArray(arena, "set", "volume", "67");
            assertTrue(LibMpv.mpv_command_node_async(ctx, 778, args) >= 0);

            MemorySegment event = waitForEvent(ctx, MPV_EVENT_COMMAND_REPLY, 5);
            assertNotNull(event, "no MPV_EVENT_COMMAND_REPLY received");
            assertEquals(778, MpvTestUtil.eventReplyUserdata(event));
            assertEquals(MPV_ERROR_SUCCESS, MpvTestUtil.eventError(event));
            assertEquals(67.0, getVolumeDouble(arena));
        }
    }

    @Test
    void commandAsyncInvalid() {
        assertTrue(LibMpv.mpv_command_async(ctx, 779, "definitely-not-a-command") < 0);
    }

    @Test
    void abortAsyncCommand() {
        assertTrue(LibMpv.mpv_command_async(ctx, 42, "set", "volume", "5") >= 0);
        LibMpv.mpv_abort_async_command(ctx, 42);

        MemorySegment event = waitForEvent(ctx, MPV_EVENT_COMMAND_REPLY, 5);
        assertNotNull(event, "no MPV_EVENT_COMMAND_REPLY received");
    }

    @Test
    void waitAsyncRequests() {
        assertTrue(LibMpv.mpv_command_async(ctx, 43, "set", "volume", "6") >= 0);
        LibMpv.mpv_wait_async_requests(ctx);

        MemorySegment event = waitForEvent(ctx, MPV_EVENT_COMMAND_REPLY, 1);
        assertNotNull(event, "no MPV_EVENT_COMMAND_REPLY received");
    }
}
