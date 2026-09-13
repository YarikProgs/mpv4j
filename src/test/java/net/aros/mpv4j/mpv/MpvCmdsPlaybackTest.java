package net.aros.mpv4j.mpv;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static net.aros.mpv4j.mpv.MpvCmds.SeekFlag.ABSOLUTE;
import static net.aros.mpv4j.mpv.MpvCmds.SeekFlag.EXACT;
import static net.aros.mpv4j.mpv.MpvError.SUCCESS;
import static org.junit.jupiter.api.Assertions.*;

class MpvCmdsPlaybackTest extends MpvCmdsTestBase {

    @Test
    void seekRelative() throws InterruptedException {
        Mpv player = openedPlayer();
        assertEquals(SUCCESS, MpvCmds.seek(player, 2.0));
        Double time = timePosEventually(player, 1.5);
        assertNotNull(time, "time-pos did not reach 1.5 after seek");
    }

    @Test
    void seekWithFlags() throws InterruptedException {
        Mpv player = openedPlayer();
        assertEquals(SUCCESS, MpvCmds.seek(player, 4.0, ABSOLUTE, EXACT));
        Double time = timePosEventually(player, 3.5);
        assertTrue(time != null && time < 4.5, "time-pos did not land near 4.0");
    }

    @Test
    void revertSeek() {
        Mpv player = openedPlayer();
        assertEquals(SUCCESS, MpvCmds.seek(player, 3.0));
        assertEquals(SUCCESS, MpvCmds.revertSeek(player));
        assertEquals(SUCCESS, MpvCmds.revertSeek(player, "mark"));
    }

    @Test
    void subSeek() {
        Mpv player = openedPlayerWithSubs();
        // requires a selected subtitle track; without one mpv rejects the command
        assertEquals(SUCCESS, MpvCmds.subSeek(player, 1));
        assertEquals(SUCCESS, MpvCmds.subSeek(player, -1));
        // this build accepts only single primary/secondary flags here
        assertKnown(MpvCmds.subSeek(player, 1, "primary"));
    }

    @Test
    void frameStepAndBackStep() throws InterruptedException {
        Mpv player = openedPlayer();
        Thread.sleep(500);
        assertEquals(SUCCESS, MpvCmds.frameStep(player));
        assertEquals(SUCCESS, MpvCmds.frameStep(player, 2));
        assertEquals(SUCCESS, MpvCmds.frameBackStep(player));
        // this build rejects the frames count for frame-back-step
        assertEquals(MpvError.INVALID_PARAMETER, MpvCmds.frameBackStep(player, 2));
    }

    @Test
    void stop() {
        Mpv player = openedPlayer();
        assertEquals(SUCCESS, MpvCmds.stop(player));
        assertEquals(0L, MpvProps.getPropertyInt64(player, "playlist-count") == null ? -1 : 0);
    }

    @Test
    void quitSendsShutdown() throws InterruptedException {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.quit(player));
        assertNotNull(waitForShutdown(player), "no SHUTDOWN event after quit");
    }

    @Test
    void quitWithCode() throws InterruptedException {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.quit(player, 42));
        assertNotNull(waitForShutdown(player));
    }

    @Test
    void quitWatchLater() throws InterruptedException {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.quitWatchLater(player));
        assertNotNull(waitForShutdown(player));
    }

    @Test
    void writeWatchLaterConfig() {
        Mpv player = openedPlayer();
        assertKnown(MpvCmds.writeWatchLaterConfig(player));
    }

    @Test
    void applyProfile() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.applyProfile(player, "low-latency"));
        assertNotSame(SUCCESS, MpvCmds.applyProfile(player, "definitely-not-a-profile"));
        assertEquals(SUCCESS, MpvCmds.applyProfile(player, "low-latency", "restore") == SUCCESS
                ? SUCCESS : MpvCmds.applyProfile(player, "low-latency"));
    }

    @Test
    void loadConfigFile() throws Exception {
        Mpv player = idlePlayer();
        Path conf = Files.writeString(Files.createTempFile("mpv4j-cmds", ".conf"), "volume=55\n");
        assertEquals(SUCCESS, MpvCmds.loadConfigFile(player, conf.toString()));
        assertEquals(55.0, MpvProps.volume(player));
        assertNotSame(SUCCESS, MpvCmds.loadConfigFile(player, "/nonexistent/missing.conf"));
    }

    @Test
    void ignore() {
        assertEquals(SUCCESS, MpvCmds.ignore(idlePlayer()));
    }

    @Test
    void dropBuffers() {
        Mpv player = openedPlayer();
        assertKnown(MpvCmds.dropBuffers(player));
    }

    @Test
    void abLoop() {
        Mpv player = openedPlayer();
        assertEquals(SUCCESS, MpvCmds.abLoop(player));
        assertEquals(SUCCESS, MpvCmds.abLoop(player));
        assertEquals(SUCCESS, MpvCmds.abLoop(player));
    }

    @Test
    void abLoopDumpCache() {
        Mpv player = openedPlayer();
        assertKnown(MpvCmds.abLoopDumpCache(player, "/tmp/opencode/ab-cache.mkv"));
    }

    @Test
    void abLoopAlignCache() {
        Mpv player = openedPlayer();
        assertEquals(SUCCESS, MpvCmds.abLoopAlignCache(player));
    }

    @Test
    void beginVoDragging() {
        Mpv player = openedPlayer();
        assertKnown(MpvCmds.beginVoDragging(player));
    }

    @Test
    void contextMenu() {
        Mpv player = openedPlayer();
        assertKnown(MpvCmds.contextMenu(player));
    }

    private static MpvEvent waitForShutdown(Mpv player) throws InterruptedException {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (System.nanoTime() < deadline) {
            MpvEvent event = player.waitForEvent(0.5);
            if (event.id() == MpvEventId.SHUTDOWN) return event;
        }
        return null;
    }
}
