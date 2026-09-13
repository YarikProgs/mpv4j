package net.aros.mpv4j.mpv;

import org.junit.jupiter.api.Test;

import static net.aros.mpv4j.mpv.MpvCmds.CycleDirection.DOWN;
import static net.aros.mpv4j.mpv.MpvError.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;

class MpvCmdsPropertyTest extends MpvCmdsTestBase {

    @Test
    void set() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.set(player, "volume", "77"));
        assertEquals(77.0, MpvProps.volume(player));
    }

    @Test
    void del() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvProps.setPropertyString(player, "user-data/x", "temp"));
        assertEquals(SUCCESS, MpvCmds.del(player, "user-data/x"));
        assertNull(MpvProps.getPropertyString(player, "user-data/x"));
    }

    @Test
    void add() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.add(player, "volume", 10));
        assertEquals(110.0, MpvProps.volume(player));
    }

    @Test
    void multiply() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.multiply(player, "volume", 0.5));
        assertEquals(50.0, MpvProps.volume(player));
    }

    @Test
    void cycle() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.cycle(player, "mute"));
        assertEquals(Boolean.TRUE, MpvProps.muted(player));
        assertEquals(SUCCESS, MpvCmds.cycle(player, "mute"));
        assertEquals(Boolean.FALSE, MpvProps.muted(player));
        assertEquals(SUCCESS, MpvCmds.cycle(player, "mute", DOWN));
        assertEquals(Boolean.TRUE, MpvProps.muted(player));
    }

    @Test
    void changeList() throws Exception {
        Mpv player = idlePlayer();
        java.nio.file.Path shader = java.nio.file.Files.writeString(
                java.nio.file.Files.createTempFile("mpv4j-cl", ".glsl"), "//!HOOK MAIN\n");

        assertEquals(SUCCESS, MpvCmds.changeList(player, "glsl-shaders", "append", shader.toString()));
        assertEquals(java.util.List.of(shader.toString()), MpvProps.getShaders(player));

        assertEquals(SUCCESS, MpvCmds.changeList(player, "glsl-shaders", "clr", ""));
        assertTrue(MpvProps.getShaders(player).isEmpty());
    }
}
