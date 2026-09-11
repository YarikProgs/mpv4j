package net.aros.mpv4j;

import net.aros.mpv4j.raw.LibMpv;
import org.junit.jupiter.api.Test;

import static net.aros.mpv4j.raw.LibMpv.MPV_ERROR_SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HookApiTest extends MpvTestBase {

    @Test
    void hookAdd() {
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_hook_add(ctx, 0, "on_load", 0));
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_hook_add(ctx, 1, "on_unload", 0));
    }

    @Test
    void hookAddUnknownName() {
        assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_hook_add(ctx, 0, "definitely-not-a-hook", 0));
    }

    @Test
    void hookContinueUnknownId() {
        assertTrue(LibMpv.mpv_hook_continue(ctx, 424242) < 0);
    }
}
