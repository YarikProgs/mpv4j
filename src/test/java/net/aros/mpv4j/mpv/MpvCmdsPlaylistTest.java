package net.aros.mpv4j.mpv;

import net.aros.mpv4j.TestMedia;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Path;

import static net.aros.mpv4j.mpv.MpvCmds.LoadfileMode.APPEND;
import static net.aros.mpv4j.mpv.MpvCmds.LoadfileMode.APPEND_PLAY;
import static net.aros.mpv4j.mpv.MpvCmds.LoadfileMode.INSERT_NEXT;
import static net.aros.mpv4j.mpv.MpvCmds.LoadfileMode.INSERT_NEXT_PLAY;
import static net.aros.mpv4j.mpv.MpvCmds.LoadlistMode;
import static net.aros.mpv4j.mpv.MpvCmds.PlayIndexSpecial;
import static net.aros.mpv4j.mpv.MpvError.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MpvCmdsPlaylistTest extends MpvCmdsTestBase {

    private static Path secondFile() throws Exception {
        return Files.writeString(Files.createTempFile("mpv4j-second", ".mp4"), "dummy");
    }

    @Test
    void loadfileAllModes() throws Exception {
        Mpv player = idlePlayer();
        Path media = TestMedia.plainVideo();
        org.junit.jupiter.api.Assumptions.assumeTrue(media != null, "ffmpeg not available");

        assertEquals(SUCCESS, MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.REPLACE));
        TestMedia.waitForFileLoaded(player);
        assertEquals(1L, MpvProps.getPropertyInt64(player, "playlist-count"));

        assertEquals(SUCCESS, MpvCmds.loadfile(player, media.toString(), APPEND));
        assertEquals(2L, MpvProps.getPropertyInt64(player, "playlist-count"));

        assertEquals(SUCCESS, MpvCmds.loadfile(player, media.toString(), INSERT_NEXT));
        assertEquals(3L, MpvProps.getPropertyInt64(player, "playlist-count"));

        assertEquals(SUCCESS, MpvCmds.loadfile(player, media.toString(), INSERT_NEXT_PLAY));
        assertEquals(4L, MpvProps.getPropertyInt64(player, "playlist-count"));

        assertEquals(SUCCESS, MpvCmds.loadfile(player, media.toString(), APPEND_PLAY));
        assertEquals(5L, MpvProps.getPropertyInt64(player, "playlist-count"));

        assertEquals(SUCCESS, MpvCmds.loadfile(player, media.toString(), APPEND, 1));
        assertEquals(6L, MpvProps.getPropertyInt64(player, "playlist-count"));
    }

    @Test
    void loadfileWithOptions() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.loadfile(player, "demo.mp4", MpvCmds.LoadfileMode.REPLACE, -1, "volume=33"));
    }

    @Test
    void loadlist() throws Exception {
        Mpv player = idlePlayer();
        Path media = TestMedia.plainVideo();
        org.junit.jupiter.api.Assumptions.assumeTrue(media != null, "ffmpeg not available");

        Path list = Files.createTempFile("mpv4j-list", ".m3u");
        Files.writeString(list, media.toString() + "\n" + media.toString() + "\n");

        assertEquals(SUCCESS, MpvCmds.loadlist(player, list.toString()));
        assertEquals(2L, MpvProps.getPropertyInt64(player, "playlist-count"));

        assertEquals(SUCCESS, MpvCmds.loadlist(player, list.toString(), LoadlistMode.APPEND));
        assertEquals(4L, MpvProps.getPropertyInt64(player, "playlist-count"));

        assertEquals(SUCCESS, MpvCmds.loadlist(player, list.toString(), LoadlistMode.INSERT_AT, 1));
        assertEquals(6L, MpvProps.getPropertyInt64(player, "playlist-count"));
    }

    @Test
    void playlistNextPrev() throws Exception {
        Mpv player = idlePlayer();
        Path media = TestMedia.plainVideo();
        org.junit.jupiter.api.Assumptions.assumeTrue(media != null, "ffmpeg not available");

        assertEquals(SUCCESS, MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.REPLACE));
        TestMedia.waitForFileLoaded(player);
        MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.APPEND);

        assertEquals(SUCCESS, MpvCmds.playlistNext(player));
        assertEquals(1L, MpvProps.getPropertyInt64(player, "playlist-current-pos"));

        assertEquals(SUCCESS, MpvCmds.playlistPrev(player));
        assertEquals(0L, MpvProps.getPropertyInt64(player, "playlist-current-pos"));

        assertEquals(SUCCESS, MpvCmds.playlistNext(player, MpvCmds.PlaylistNextFlag.FORCE));
        assertEquals(SUCCESS, MpvCmds.playlistPrev(player, MpvCmds.PlaylistNextFlag.WEAK));

        assertKnown(MpvCmds.playlistNextPlaylist(player));
        assertKnown(MpvCmds.playlistPrevPlaylist(player));
    }

    @Test
    void playlistPlayIndex() throws Exception {
        Mpv player = idlePlayer();
        Path media = TestMedia.plainVideo();
        org.junit.jupiter.api.Assumptions.assumeTrue(media != null, "ffmpeg not available");

        MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.REPLACE);
        MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.APPEND);

        assertEquals(SUCCESS, MpvCmds.playlistPlayIndex(player, 1));
        assertEquals(1L, MpvProps.getPropertyInt64(player, "playlist-current-pos"));

        assertEquals(SUCCESS, MpvCmds.playlistPlayIndex(player, PlayIndexSpecial.CURRENT));
        assertEquals(1L, MpvProps.getPropertyInt64(player, "playlist-current-pos"));

        assertEquals(SUCCESS, MpvCmds.playlistPlayIndex(player, PlayIndexSpecial.NONE));
        assertEquals(-1L, MpvProps.getPropertyInt64(player, "playlist-current-pos"));
    }

    @Test
    void playlistClear() throws Exception {
        Mpv player = idlePlayer();
        Path media = TestMedia.plainVideo();
        org.junit.jupiter.api.Assumptions.assumeTrue(media != null, "ffmpeg not available");

        assertEquals(SUCCESS, MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.REPLACE));
        TestMedia.waitForFileLoaded(player);
        MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.REPLACE);
        assertEquals(SUCCESS, MpvCmds.playlistClear(player));
        assertEquals(1L, MpvProps.getPropertyInt64(player, "playlist-count"));
    }

    @Test
    void playlistRemove() throws Exception {
        Mpv player = idlePlayer();
        Path media = TestMedia.plainVideo();
        org.junit.jupiter.api.Assumptions.assumeTrue(media != null, "ffmpeg not available");

        MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.REPLACE);
        MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.APPEND);
        assertEquals(SUCCESS, MpvCmds.playlistRemove(player, 1));
        assertEquals(1L, MpvProps.getPropertyInt64(player, "playlist-count"));
    }

    @Test
    void playlistMove() throws Exception {
        Mpv player = idlePlayer();
        Path media = TestMedia.plainVideo();
        org.junit.jupiter.api.Assumptions.assumeTrue(media != null, "ffmpeg not available");

        MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.REPLACE);
        MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.APPEND);
        assertEquals(SUCCESS, MpvCmds.playlistMove(player, 1, 0));
    }

    @Test
    void playlistShuffleUnshuffle() throws Exception {
        Mpv player = idlePlayer();
        Path media = TestMedia.plainVideo();
        org.junit.jupiter.api.Assumptions.assumeTrue(media != null, "ffmpeg not available");

        MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.REPLACE);
        MpvCmds.loadfile(player, media.toString(), MpvCmds.LoadfileMode.APPEND);
        assertEquals(SUCCESS, MpvCmds.playlistShuffle(player));
        assertEquals(SUCCESS, MpvCmds.playlistUnshuffle(player));
        assertEquals(2L, MpvProps.getPropertyInt64(player, "playlist-count"));
    }
}
