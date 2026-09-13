package net.aros.mpv4j.mpv;

import net.aros.mpv4j.TestMedia;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.nio.file.Path;

import static net.aros.mpv4j.mpv.MpvError.INVALID_PARAMETER;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

abstract class MpvCmdsTestBase {
    Mpv mpv;

    @BeforeEach
    void createMpv() {
        mpv = Mpv.create();
    }

    @AfterEach
    void closeMpv() {
        if (mpv != null) mpv.close();
    }

    Mpv idlePlayer() {
        MpvOps.setOptionString(mpv, "vo", "null");
        MpvOps.setOptionString(mpv, "ao", "null");
        org.junit.jupiter.api.Assertions.assertEquals(MpvError.SUCCESS, mpv.initialize());
        return mpv;
    }

    Mpv openedPlayer() {
        Path media = TestMedia.plainVideo();
        assumeTrue(media != null, "ffmpeg not available");
        Mpv player = idlePlayer();
        org.junit.jupiter.api.Assertions.assertEquals(MpvError.SUCCESS, MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.REPLACE));
        TestMedia.waitForFileLoaded(player);
        return player;
    }

    Mpv openedPlayerWithSubs() {
        Path media = TestMedia.multiTrackMkv();
        assumeTrue(media != null, "ffmpeg not available");
        Mpv player = idlePlayer();
        org.junit.jupiter.api.Assertions.assertEquals(MpvError.SUCCESS, MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.REPLACE));
        TestMedia.waitForFileLoaded(player);
        org.junit.jupiter.api.Assertions.assertEquals(MpvError.SUCCESS,
                MpvProps.selectSubtitle(player, 1));
        return player;
    }

    static Double timePosEventually(Mpv player, double minSeconds) throws InterruptedException {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (System.nanoTime() < deadline) {
            Double time = MpvProps.playbackTime(player);
            if (time != null && time >= minSeconds) return time;
            Thread.sleep(50);
        }
        return null;
    }

    /** Command exists and was dispatched by the core (it did not hit the "unknown command" path). */
    static void assertKnown(MpvError error) {
        assertNotEquals(INVALID_PARAMETER, error, "command must exist in this mpv build");
        assertTrue(true);
    }
}
