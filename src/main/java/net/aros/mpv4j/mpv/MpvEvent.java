package net.aros.mpv4j.mpv;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/**
 * The wrapped event is valid until the next {@link Mpv#waitForEvent(double)} call
 * or until {@link Mpv#close()}.
 */
public final class MpvEvent {
    private final MemorySegment event;
    private MemorySegment payload;
    private MemorySegment propertyValue;

    MpvEvent(MemorySegment event) {
        this.event = event;
    }

    public MpvEventId id() {
        return MpvEventId.of(event.get(ValueLayout.JAVA_INT, 0));
    }

    public MpvError error() {
        return MpvError.of(event.get(ValueLayout.JAVA_INT, 4));
    }

    public long replyUserdata() {
        return event.get(ValueLayout.JAVA_LONG, 8);
    }

    public String propertyName() {
        return payload().get(ValueLayout.ADDRESS, 0).reinterpret(Long.MAX_VALUE).getString(0);
    }

    public MpvFormat propertyFormat() {
        return MpvFormat.of(payload().get(ValueLayout.JAVA_INT, 8));
    }

    public boolean propertyFlag() {
        return propertyValue().get(ValueLayout.JAVA_INT, 0) != 0;
    }

    public long propertyInt64() {
        return propertyValue().get(ValueLayout.JAVA_LONG, 0);
    }

    public double propertyDouble() {
        return propertyValue().get(ValueLayout.JAVA_DOUBLE, 0);
    }

    public String propertyString() {
        return propertyValue().get(ValueLayout.ADDRESS, 0).reinterpret(Long.MAX_VALUE).getString(0);
    }

    private MemorySegment payload() {
        if (payload == null) payload = event.get(ValueLayout.ADDRESS, 16).reinterpret(64);
        return payload;
    }

    private MemorySegment propertyValue() {
        if (propertyValue == null) propertyValue = payload().get(ValueLayout.ADDRESS, 16).reinterpret(64);
        return propertyValue;
    }
}
