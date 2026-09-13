package net.aros.mpv4j.mpv;

import net.aros.mpv4j.TestMedia;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static net.aros.mpv4j.mpv.MpvError.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class MpvOpsTest {

    @Test
    void rotationAndSpeedAndVolume() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, mpv.initialize());

            assertEquals(SUCCESS, MpvProps.rotate(mpv, MpvProps.Rotation.DEGREES_90));
            assertEquals(90L, MpvProps.getPropertyInt64(mpv, "video-rotate"));
            assertEquals(SUCCESS, MpvProps.rotate(mpv, MpvProps.Rotation.NONE));
            assertEquals(0L, MpvProps.getPropertyInt64(mpv, "video-rotate"));

            assertEquals(SUCCESS, MpvProps.speed(mpv, 1.5));
            assertEquals(1.5, MpvProps.getPropertyDouble(mpv, "speed"));

            assertEquals(SUCCESS, MpvProps.volume(mpv, 25.0));
            assertEquals(25.0, MpvProps.getPropertyDouble(mpv, "volume"));

            assertEquals(SUCCESS, MpvProps.muted(mpv, true));
            assertEquals(Boolean.TRUE, MpvProps.getPropertyFlag(mpv, "mute"));
        } finally {
            mpv.close();
        }
    }

    @Test
    void pauseAndToggle() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, mpv.initialize());

            assertEquals(SUCCESS, MpvProps.paused(mpv, true));
            assertEquals(Boolean.TRUE, MpvProps.getPropertyFlag(mpv, "pause"));

            assertEquals(SUCCESS, MpvCmds.togglePause(mpv));
            assertEquals(Boolean.FALSE, MpvProps.getPropertyFlag(mpv, "pause"));

            assertEquals(SUCCESS, MpvCmds.togglePause(mpv));
            assertEquals(Boolean.TRUE, MpvProps.getPropertyFlag(mpv, "pause"));
        } finally {
            mpv.close();
        }
    }

    @Test
    void playEnqueueAndSeek() throws InterruptedException {
        Path media = TestMedia.plainVideo();
        assumeTrue(media != null, "ffmpeg not available");

        Mpv mpv = Mpv.create();
        try {
            MpvOps.setOptionString(mpv, "vo", "null");
            MpvOps.setOptionString(mpv, "ao", "null");
            assertEquals(SUCCESS, mpv.initialize());

            assertEquals(SUCCESS, MpvCmds.loadfile(mpv, media.toString(), MpvCmds.LoadfileMode.APPEND_PLAY));
            TestMedia.waitForFileLoaded(mpv);
            assertEquals(1L, MpvProps.getPropertyInt64(mpv, "playlist-count"));

            Path second = TestMedia.multiTrackMkv();
            assumeTrue(second != null, "ffmpeg not available");
            assertEquals(SUCCESS, MpvCmds.loadfile(mpv, second.toString(), MpvCmds.LoadfileMode.APPEND));
            assertEquals(2L, MpvProps.getPropertyInt64(mpv, "playlist-count"));

            TestMedia.waitForFileLoaded(mpv);
            assertEquals(SUCCESS, MpvCmds.seekTo(mpv, 5.0));

            Double timePos = null;
            long deadline = System.nanoTime() + 5_000_000_000L;
            while (System.nanoTime() < deadline) {
                Double current = MpvProps.playbackTime(mpv);
                if (current != null && current >= 4.5) {
                    timePos = current;
                    break;
                }
                Thread.sleep(50);
            }
            assertTrue(timePos != null, "seek did not move time-pos");
        } finally {
            mpv.close();
        }
    }

    @Test
    void fullscreenRoundtrip() {
        Mpv mpv = Mpv.create();
        try {
            MpvOps.setOptionString(mpv, "vo", "null");
            assertEquals(SUCCESS, mpv.initialize());

            assertEquals(SUCCESS, MpvProps.fullscreen(mpv, true));
            assertEquals(Boolean.TRUE, MpvProps.getPropertyFlag(mpv, "fullscreen"));
            assertEquals(SUCCESS, MpvProps.fullscreen(mpv, false));
            assertEquals(Boolean.FALSE, MpvProps.getPropertyFlag(mpv, "fullscreen"));
        } finally {
            mpv.close();
        }
    }
}
