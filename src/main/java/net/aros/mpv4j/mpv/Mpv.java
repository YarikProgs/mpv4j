package net.aros.mpv4j.mpv;

import net.aros.mpv4j.raw.LibMpv;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

public final class Mpv implements AutoCloseable {
    private final MemorySegment ctx;
    private final boolean ownsCore;

    private Mpv(MemorySegment ctx, boolean ownsCore) {
        this.ctx = ctx;
        this.ownsCore = ownsCore;
    }

    public static Mpv create() {
        MemorySegment ctx = LibMpv.mpv_create();
        if (ctx.address() == 0) throw new IllegalStateException("mpv_create() failed");
        return new Mpv(ctx, true);
    }

    public Mpv createClient(String name) {
        MemorySegment client = LibMpv.mpv_create_client(ctx, name);
        if (client.address() == 0) throw new IllegalStateException("mpv_create_client() failed");
        return new Mpv(client, false);
    }

    public Mpv createWeakClient(String name) {
        MemorySegment client = LibMpv.mpv_create_weak_client(ctx, name);
        if (client.address() == 0) throw new IllegalStateException("mpv_create_weak_client() failed");
        return new Mpv(client, false);
    }

    public MpvError initialize() {
        return MpvError.of(LibMpv.mpv_initialize(ctx));
    }

    @Override
    public void close() {
        if (ownsCore) {
            LibMpv.mpv_terminate_destroy(ctx);
        } else {
            LibMpv.mpv_destroy(ctx);
        }
    }

    public void destroy() {
        LibMpv.mpv_destroy(ctx);
    }

    public String clientName() {
        return LibMpv.mpv_client_name(ctx);
    }

    public long clientId() {
        return LibMpv.mpv_client_id(ctx);
    }

    public MpvError setOptionString(String name, String value) {
        return MpvError.of(LibMpv.mpv_set_option_string(ctx, name, value));
    }

    public MpvError setPropertyString(String name, String value) {
        return MpvError.of(LibMpv.mpv_set_property_string(ctx, name, value));
    }

    public MpvError setProperty(String name, boolean value) {
        try (Arena arena = Arena.ofConfined()) {
            return MpvError.of(LibMpv.mpv_set_property(
                    ctx, name, MpvFormat.FLAG.code, arena.allocateFrom(ValueLayout.JAVA_INT, value ? 1 : 0)));
        }
    }

    public MpvError setProperty(String name, long value) {
        try (Arena arena = Arena.ofConfined()) {
            return MpvError.of(LibMpv.mpv_set_property(
                    ctx, name, MpvFormat.INT64.code, arena.allocateFrom(ValueLayout.JAVA_LONG, value)));
        }
    }

    public MpvError setProperty(String name, double value) {
        try (Arena arena = Arena.ofConfined()) {
            return MpvError.of(LibMpv.mpv_set_property(
                    ctx, name, MpvFormat.DOUBLE.code, arena.allocateFrom(ValueLayout.JAVA_DOUBLE, value)));
        }
    }

    public MpvError delProperty(String name) {
        return MpvError.of(LibMpv.mpv_del_property(ctx, name));
    }

    public String getPropertyString(String name) {
        MemorySegment value = LibMpv.mpv_get_property_string(ctx, name);
        return value.address() == 0 ? null : value.reinterpret(Long.MAX_VALUE).getString(0);
    }

    public Boolean getPropertyFlag(String name) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = arena.allocate(ValueLayout.JAVA_INT);
            if (LibMpv.mpv_get_property(ctx, name, MpvFormat.FLAG.code, out) != LibMpv.MPV_ERROR_SUCCESS) return null;
            return out.get(ValueLayout.JAVA_INT, 0) != 0;
        }
    }

    public Long getPropertyInt64(String name) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = arena.allocate(ValueLayout.JAVA_LONG);
            if (LibMpv.mpv_get_property(ctx, name, MpvFormat.INT64.code, out) != LibMpv.MPV_ERROR_SUCCESS) return null;
            return out.get(ValueLayout.JAVA_LONG, 0);
        }
    }

    public Double getPropertyDouble(String name) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = arena.allocate(ValueLayout.JAVA_DOUBLE);
            if (LibMpv.mpv_get_property(ctx, name, MpvFormat.DOUBLE.code, out) != LibMpv.MPV_ERROR_SUCCESS) return null;
            return out.get(ValueLayout.JAVA_DOUBLE, 0);
        }
    }

    public MpvError command(String... args) {
        return MpvError.of(LibMpv.mpv_command(ctx, args));
    }

    public MpvError commandString(String command) {
        return MpvError.of(LibMpv.mpv_command_string(ctx, command));
    }

    public MpvError commandAsync(long replyUserdata, String... args) {
        return MpvError.of(LibMpv.mpv_command_async(ctx, replyUserdata, args));
    }

    public void abortAsyncCommand(long replyUserdata) {
        LibMpv.mpv_abort_async_command(ctx, replyUserdata);
    }

    public void waitAsyncRequests() {
        LibMpv.mpv_wait_async_requests(ctx);
    }

    public MpvError observeProperty(long replyUserdata, String name, MpvFormat format) {
        return MpvError.of(LibMpv.mpv_observe_property(ctx, replyUserdata, name, format.code));
    }

    public int unobserveProperty(long replyUserdata) {
        return LibMpv.mpv_unobserve_property(ctx, replyUserdata);
    }

    public MpvEvent waitForEvent(double timeoutSeconds) {
        return new MpvEvent(LibMpv.mpv_wait_event(ctx, timeoutSeconds));
    }

    public void wakeup() {
        LibMpv.mpv_wakeup(ctx);
    }

    public MpvError requestLogMessages(String minLevel) {
        return MpvError.of(LibMpv.mpv_request_log_messages(ctx, minLevel));
    }

    public MpvError requestEvent(MpvEventId event, boolean enable) {
        return MpvError.of(LibMpv.mpv_request_event(ctx, event.code, enable ? 1 : 0));
    }

    MemorySegment raw() {
        return ctx;
    }
}
