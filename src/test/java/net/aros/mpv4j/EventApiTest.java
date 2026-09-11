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
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static net.aros.mpv4j.MpvTestUtil.drainEvents;
import static net.aros.mpv4j.MpvTestUtil.eventId;
import static net.aros.mpv4j.raw.LibMpv.*;
import static org.junit.jupiter.api.Assertions.*;

class EventApiTest extends MpvTestBase {

    @Test
    void eventName() {
        assertEquals("none", LibMpv.mpv_event_name(MPV_EVENT_NONE));
        assertEquals("end-file", LibMpv.mpv_event_name(MPV_EVENT_END_FILE));
        assertEquals("property-change", LibMpv.mpv_event_name(MPV_EVENT_PROPERTY_CHANGE));
        assertNull(LibMpv.mpv_event_name(-9999));
        assertNull(LibMpv.mpv_event_name(9999));
    }

    @Test
    void waitEventPoll() {
        MemorySegment event = LibMpv.mpv_wait_event(ctx, 0);
        assertNotNull(event);
        assertTrue(eventId(event) >= 0);
        drainEvents(ctx);
    }

    @Test
    void waitEventTimeout() {
        drainEvents(ctx);
        long start = System.nanoTime();
        MemorySegment event = LibMpv.mpv_wait_event(ctx, 0.3);
        long elapsed = System.nanoTime() - start;
        assertNotNull(event);
        assertEquals(MPV_EVENT_NONE, eventId(event));
        assertTrue(elapsed >= 200_000_000L, "returned too early: " + elapsed + "ns");
    }

    @Test
    void wakeup() throws Exception {
        drainEvents(ctx);

        AtomicReference<MemorySegment> eventRef = new AtomicReference<>();
        AtomicLong elapsed = new AtomicLong();
        Thread waiter = new Thread(() -> {
            long start = System.nanoTime();
            eventRef.set(LibMpv.mpv_wait_event(ctx, 10.0));
            elapsed.set(System.nanoTime() - start);
        });
        waiter.start();
        Thread.sleep(200);
        LibMpv.mpv_wakeup(ctx);
        waiter.join(3000);

        assertFalse(waiter.isAlive(), "mpv_wait_event() was not interrupted by mpv_wakeup()");
        int id = eventId(eventRef.get());
        assertTrue(id == MPV_EVENT_NONE || id == MPV_EVENT_IDLE, "unexpected event: " + id);
        assertTrue(elapsed.get() < 3_000_000_000L);
    }

    @Test
    void requestEvent() {
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_request_event(ctx, MPV_EVENT_AUDIO_RECONFIG, 0));
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_request_event(ctx, MPV_EVENT_AUDIO_RECONFIG, 1));
        assertEquals(MPV_ERROR_INVALID_PARAMETER, LibMpv.mpv_request_event(ctx, 9999, 1));
    }

    @Test
    void requestLogMessages() {
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_request_log_messages(ctx, "info"));
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_request_log_messages(ctx, "no"));
        assertEquals(MPV_ERROR_INVALID_PARAMETER, LibMpv.mpv_request_log_messages(ctx, "not-a-level"));
    }

    @Test
    void logMessagesReceived() {
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_request_log_messages(ctx, "debug"));
        assertTrue(LibMpv.mpv_command_string(ctx, "definitely-not-a-command") < 0);

        MemorySegment event = MpvTestUtil.waitForEvent(ctx, MPV_EVENT_LOG_MESSAGE, 5);
        assertNotNull(event, "no MPV_EVENT_LOG_MESSAGE received");

        MemorySegment msg = MpvTestUtil.eventData(event);
        String prefix = MpvTestUtil.str(msg.get(ValueLayout.ADDRESS, 0));
        String level = MpvTestUtil.str(msg.get(ValueLayout.ADDRESS, 8));
        int logLevel = msg.get(ValueLayout.JAVA_INT, 24);
        assertNotNull(prefix);
        assertNotNull(level);
        assertTrue(logLevel > MPV_LOG_LEVEL_NONE && logLevel <= MPV_LOG_LEVEL_TRACE, "unexpected log level " + logLevel);
    }

    @Test
    void eventToNode() {
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_observe_property(ctx, 321, "pause", MPV_FORMAT_FLAG));
        MemorySegment event = MpvTestUtil.waitForEvent(ctx, MPV_EVENT_PROPERTY_CHANGE, 5);
        assertNotNull(event);

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment dst = arena.allocate(LibMpv.MPV_NODE_LAYOUT);
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_event_to_node(dst, event));
            assertEquals(MPV_FORMAT_NODE_MAP, dst.get(ValueLayout.JAVA_INT, MpvTestUtil.NODE_FORMAT));
            LibMpv.mpv_free_node_contents(dst);
        }
    }

    private static final AtomicInteger WAKEUPS = new AtomicInteger();

    private static void onWakeup(MemorySegment userdata) {
        WAKEUPS.incrementAndGet();
    }

    @Test
    void setWakeupCallback() throws Throwable {
        MethodHandle target = MethodHandles.lookup()
                .findStatic(EventApiTest.class, "onWakeup",
                        MethodType.methodType(void.class, MemorySegment.class));
        MemorySegment stub = Linker.nativeLinker()
                .upcallStub(target, FunctionDescriptor.ofVoid(ValueLayout.ADDRESS), Arena.global());

        WAKEUPS.set(0);
        LibMpv.mpv_set_wakeup_callback(ctx, stub, MemorySegment.NULL);
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_request_log_messages(ctx, "debug"));
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_observe_property(ctx, 1, "volume", MPV_FORMAT_DOUBLE));

        long deadline = System.nanoTime() + 3_000_000_000L;
        while (WAKEUPS.get() == 0 && System.nanoTime() < deadline) {
            Thread.sleep(50);
        }
        assertTrue(WAKEUPS.get() > 0, "wakeup callback was never invoked");

        LibMpv.mpv_set_wakeup_callback(ctx, MemorySegment.NULL, MemorySegment.NULL);
    }
}
