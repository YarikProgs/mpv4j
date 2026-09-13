package net.aros.mpv4j.mpv;

import org.junit.jupiter.api.Test;

import static net.aros.mpv4j.mpv.MpvCmds.FilterOp.ADD;
import static net.aros.mpv4j.mpv.MpvCmds.FilterOp.CLR;
import static net.aros.mpv4j.mpv.MpvCmds.FilterOp.REMOVE;
import static net.aros.mpv4j.mpv.MpvCmds.FilterOp.SET;
import static net.aros.mpv4j.mpv.MpvCmds.FilterOp.TOGGLE;
import static net.aros.mpv4j.mpv.MpvError.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MpvCmdsFiltersTest extends MpvCmdsTestBase {

    @Test
    void vfSetAddRemoveClr() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.vf(player, SET, "format=yuv420p"));
        assertTrue(MpvProps.getPropertyString(player, "vf").contains("format"));
        assertEquals(SUCCESS, MpvCmds.vf(player, ADD, "crop=64:64"));
        assertEquals(SUCCESS, MpvCmds.vf(player, REMOVE, "crop=64:64"));
        assertEquals(SUCCESS, MpvCmds.vf(player, TOGGLE, "crop=64:64"));
        assertEquals(SUCCESS, MpvCmds.vf(player, CLR, ""));
        assertEquals("", MpvProps.getPropertyString(player, "vf"));
    }

    @Test
    void afSetAddRemoveClr() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.af(player, SET, "volume"));
        assertTrue(MpvProps.getPropertyString(player, "af").contains("volume"));
        assertEquals(SUCCESS, MpvCmds.af(player, ADD, "dynaudnorm"));
        assertEquals(SUCCESS, MpvCmds.af(player, REMOVE, "dynaudnorm"));
        assertEquals(SUCCESS, MpvCmds.af(player, TOGGLE, "dynaudnorm"));
        assertEquals(SUCCESS, MpvCmds.af(player, CLR, ""));
        assertEquals("", MpvProps.getPropertyString(player, "af"));
    }

    @Test
    void vfCommandAndAfCommand() {
        Mpv player = openedPlayer();
        // no filter with such label is loaded -> the command dispatches but fails;
        // we only require the command to be known to the core
        assertKnown(MpvCmds.vfCommand(player, "no-such-label", "command", "arg"));
        assertKnown(MpvCmds.afCommand(player, "no-such-label", "command", "arg"));
        assertKnown(MpvCmds.vfCommand(player, "no-such-label", "command", "arg", "all"));
        assertKnown(MpvCmds.afCommand(player, "no-such-label", "command", "arg", "all"));
    }

    @Test
    void dumpCache() {
        Mpv player = openedPlayer();
        assertKnown(MpvCmds.dumpCache(player, "0", "1", "/tmp/opencode/cache-dump.mkv"));
    }

    @Test
    void genericRun() {
        Mpv player = openedPlayer();
        assertEquals(SUCCESS, MpvCmds.run(player, "seek", "1", "relative"));
    }
}
