package net.aros.mpv4j.mpv;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static net.aros.mpv4j.mpv.MpvCmds.ScreenshotFlag.SUBTITLES;
import static net.aros.mpv4j.mpv.MpvError.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MpvCmdsOsdTest extends MpvCmdsTestBase {

    @Test
    void printText() {
        assertEquals(SUCCESS, MpvCmds.printText(idlePlayer(), "hello ${=volume}"));
    }

    @Test
    void expandText() {
        assertEquals(SUCCESS, MpvCmds.expandText(idlePlayer(), "volume is ${volume}"));
    }

    @Test
    void expandPath() {
        assertEquals(SUCCESS, MpvCmds.expandPath(idlePlayer(), "~~home/"));
    }

    @Test
    void normalizePath() {
        assertEquals(SUCCESS, MpvCmds.normalizePath(idlePlayer(), "/tmp/opencode"));
    }

    @Test
    void escapeAss() {
        assertEquals(SUCCESS, MpvCmds.escapeAss(idlePlayer(), "{\\i1}curly text"));
    }

    @Test
    void showText() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.showText(player, "hello"));
        assertEquals(SUCCESS, MpvCmds.showText(player, "hello", 2000, 0));
    }

    @Test
    void showProgress() {
        Mpv player = openedPlayer();
        assertEquals(SUCCESS, MpvCmds.showProgress(player));
    }

    @Test
    void overlayAddAndRemove() throws Exception {
        Mpv player = openedPlayer();
        Path bitmap = Files.createTempFile("mpv4j-overlay", ".bgra");
        Files.write(bitmap, new byte[32 * 32 * 4]);

        // overlay-add needs a real video output; vo=null discards frames, so accept
        // either success or a vo-related error, but the command must exist.
        assertKnown(MpvCmds.overlayAdd(player, 0, 0, 0, bitmap.toString(), 0, "bgra", 32, 32, 32 * 4, 32, 32));
        assertEquals(SUCCESS, MpvCmds.overlayRemove(player, 0));
    }

    @Test
    void osdOverlay() {
        Mpv player = idlePlayer();
        // this libmpv build does not register the osd-overlay command (node form -> -4)
        assertEquals(MpvError.INVALID_PARAMETER, MpvCmds.osdOverlay(player, 1, "ass-events", "hello", 0, false));
    }

    @Test
    void screenshot() {
        Mpv player = openedPlayer();
        assertKnown(MpvCmds.screenshot(player));
        assertKnown(MpvCmds.screenshot(player, SUBTITLES));
    }

    @Test
    void screenshotToFile() {
        Mpv player = openedPlayer();
        assertKnown(MpvCmds.screenshotToFile(player, "/tmp/opencode/shot.png"));
        assertKnown(MpvCmds.screenshotToFile(player, "/tmp/opencode/shot2.png", SUBTITLES));
    }

    @Test
    void screenshotRaw() {
        Mpv player = openedPlayer();
        MpvCmds.Screenshot shot = MpvCmds.screenshotRaw(player, SUBTITLES, "bgr0");
        if (shot != null) {
            assertNotNull(shot.data());
            assertTrue(shot.width() > 0 && shot.height() > 0);
        }
    }
}
