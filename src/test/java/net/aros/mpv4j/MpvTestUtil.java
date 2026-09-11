package net.aros.mpv4j;

import net.aros.mpv4j.raw.LibMpv;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

final class MpvTestUtil {
    static final long NODE_U = 0;
    static final long NODE_FORMAT = 8;
    static final long NODE_LIST_NUM = 0;
    static final long NODE_LIST_VALUES = 8;
    static final long NODE_LIST_KEYS = 16;

    private MpvTestUtil() {
    }

    static String str(MemorySegment seg) {
        return MemorySegment.NULL.equals(seg) ? null : seg.reinterpret(Long.MAX_VALUE).getString(0);
    }

    static int eventId(MemorySegment event) {
        return event.get(ValueLayout.JAVA_INT, 0);
    }

    static int eventError(MemorySegment event) {
        return event.get(ValueLayout.JAVA_INT, 4);
    }

    static long eventReplyUserdata(MemorySegment event) {
        return event.get(ValueLayout.JAVA_LONG, 8);
    }

    static MemorySegment eventData(MemorySegment event) {
        return event.get(ValueLayout.ADDRESS, 16).reinterpret(64);
    }

    static String propertyName(MemorySegment prop) {
        return str(prop.get(ValueLayout.ADDRESS, 0));
    }

    static int propertyFormat(MemorySegment prop) {
        return prop.get(ValueLayout.JAVA_INT, 8);
    }

    static MemorySegment propertyData(MemorySegment prop) {
        return prop.get(ValueLayout.ADDRESS, 16).reinterpret(64);
    }

    static MemorySegment waitForEvent(MemorySegment ctx, int eventId, double timeoutSeconds) {
        long deadline = System.nanoTime() + (long) (timeoutSeconds * 1_000_000_000L);
        while (System.nanoTime() < deadline) {
            MemorySegment event = LibMpv.mpv_wait_event(ctx, 0.1);
            if (eventId(event) == eventId) return event;
        }
        return null;
    }

    static void drainEvents(MemorySegment ctx) {
        MemorySegment event;
        do {
            event = LibMpv.mpv_wait_event(ctx, 0);
        } while (eventId(event) != LibMpv.MPV_EVENT_NONE);
    }

    static MemorySegment nodeString(Arena arena, String value) {
        MemorySegment node = arena.allocate(LibMpv.MPV_NODE_LAYOUT);
        node.set(ValueLayout.ADDRESS, NODE_U, arena.allocateFrom(value));
        node.set(ValueLayout.JAVA_INT, NODE_FORMAT, LibMpv.MPV_FORMAT_STRING);
        return node;
    }

    static MemorySegment nodeStringArray(Arena arena, String... values) {
        MemorySegment arr = arena.allocate(LibMpv.MPV_NODE_LAYOUT, values.length);
        long elem = LibMpv.MPV_NODE_LAYOUT.byteSize();
        for (int i = 0; i < values.length; i++) {
            long off = i * elem;
            arr.set(ValueLayout.ADDRESS, off + NODE_U, arena.allocateFrom(values[i]));
            arr.set(ValueLayout.JAVA_INT, off + NODE_FORMAT, LibMpv.MPV_FORMAT_STRING);
        }
        MemorySegment list = arena.allocate(LibMpv.MPV_NODE_LIST_LAYOUT);
        list.set(ValueLayout.JAVA_INT, NODE_LIST_NUM, values.length);
        list.set(ValueLayout.ADDRESS, NODE_LIST_VALUES, arr);
        list.set(ValueLayout.ADDRESS, NODE_LIST_KEYS, MemorySegment.NULL);
        MemorySegment node = arena.allocate(LibMpv.MPV_NODE_LAYOUT);
        node.set(ValueLayout.ADDRESS, NODE_U, list);
        node.set(ValueLayout.JAVA_INT, NODE_FORMAT, LibMpv.MPV_FORMAT_NODE_ARRAY);
        return node;
    }

    static String nodeAsString(MemorySegment node) {
        if (node.get(ValueLayout.JAVA_INT, NODE_FORMAT) != LibMpv.MPV_FORMAT_STRING) return null;
        return str(node.get(ValueLayout.ADDRESS, NODE_U));
    }

    static void setParam(MemorySegment params, int index, int type, MemorySegment data) {
        long off = (long) index * LibMpv.MPV_RENDER_PARAM_LAYOUT.byteSize();
        params.set(ValueLayout.JAVA_INT, off, type);
        params.set(ValueLayout.ADDRESS, off + 8, data);
    }
}
