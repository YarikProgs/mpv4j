package net.aros.mpv4j.mpv;

import net.aros.mpv4j.raw.LibMpv;

import java.lang.foreign.MemorySegment;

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
