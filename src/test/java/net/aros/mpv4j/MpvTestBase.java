package net.aros.mpv4j;

import net.aros.mpv4j.raw.LibMpv;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.lang.foreign.MemorySegment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

public abstract class MpvTestBase {
    protected MemorySegment ctx;
    protected boolean destroyed;

    @BeforeEach
    void createMpv() {
        ctx = LibMpv.mpv_create();
        assertNotEquals(0L, ctx.address(), "mpv_create() returned NULL");
        int err = LibMpv.mpv_initialize(ctx);
        assertEquals(LibMpv.MPV_ERROR_SUCCESS, err, () -> "mpv_initialize(): " + LibMpv.mpv_error_string(err));
    }

    @AfterEach
    void destroyMpv() {
        if (!destroyed && ctx != null && ctx.address() != 0) {
            LibMpv.mpv_terminate_destroy(ctx);
        }
    }
}
