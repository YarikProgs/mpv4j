package net.aros.mpv4j.mpv;

import net.aros.mpv4j.TestMedia;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static net.aros.mpv4j.mpv.MpvError.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class AudioSubtitleTest {

    @Test
    void selectAndCycleAudio() {
        Path media = TestMedia.multiTrackMkv();
        assumeTrue(media != null, "ffmpeg not available");

        Mpv mpv = Mpv.create();
        try {
            MpvOps.setOptionString(mpv, "vo", "null");
            MpvOps.setOptionString(mpv, "ao", "null");
            assertEquals(SUCCESS, mpv.initialize());
            assertEquals(SUCCESS, MpvCmds.command(mpv, "loadfile", media.toString()));
            TestMedia.waitForFileLoaded(mpv);

            assertEquals(SUCCESS, MpvProps.selectAudio(mpv, 2));
            assertEquals(2, selectedTrackId(mpv, TrackType.AUDIO));

            assertEquals(SUCCESS, MpvProps.selectAudio(mpv, 1));
            assertEquals(SUCCESS, MpvCmds.cycleAudio(mpv));
            assertEquals(2, selectedTrackId(mpv, TrackType.AUDIO));

            assertEquals(SUCCESS, MpvProps.disableAudio(mpv));
            assertTrue(MpvProps.getTrackList(mpv).stream()
                    .filter(t -> t.type() == TrackType.AUDIO)
                    .noneMatch(TrackInfo::selected));
        } finally {
            mpv.close();
        }
    }

    @Test
    void selectAndDisableSubtitles() {
        Path media = TestMedia.multiTrackMkv();
        assumeTrue(media != null, "ffmpeg not available");

        Mpv mpv = Mpv.create();
        try {
            MpvOps.setOptionString(mpv, "vo", "null");
            MpvOps.setOptionString(mpv, "ao", "null");
            assertEquals(SUCCESS, mpv.initialize());
            assertEquals(SUCCESS, MpvCmds.command(mpv, "loadfile", media.toString()));
            TestMedia.waitForFileLoaded(mpv);

            assertEquals(SUCCESS, MpvProps.selectSubtitle(mpv, 1));
            assertEquals(1, selectedTrackId(mpv, TrackType.SUB));

            assertEquals(SUCCESS, MpvProps.disableSubtitles(mpv));
            assertTrue(MpvProps.getTrackList(mpv).stream()
                    .filter(t -> t.type() == TrackType.SUB)
                    .noneMatch(TrackInfo::selected));
        } finally {
            mpv.close();
        }
    }

    @Test
    void addExternalSubtitle() throws Exception {
        Path media = TestMedia.multiTrackMkv();
        assumeTrue(media != null, "ffmpeg not available");

        Mpv mpv = Mpv.create();
        try {
            MpvOps.setOptionString(mpv, "vo", "null");
            MpvOps.setOptionString(mpv, "ao", "null");
            assertEquals(SUCCESS, mpv.initialize());
            assertEquals(SUCCESS, MpvCmds.command(mpv, "loadfile", media.toString()));
            TestMedia.waitForFileLoaded(mpv);

            Path extra = Files.createTempFile("mpv4j-extra", ".srt");
            Files.writeString(extra, "1\n00:00:00,000 --> 00:00:09,000\nexternal\n");

            assertEquals(SUCCESS, MpvCmds.addSubtitleFile(mpv, extra.toString(), true));

            List<TrackInfo> subs = MpvProps.getTrackList(mpv).stream()
                    .filter(t -> t.type() == TrackType.SUB).toList();
            assertEquals(3, subs.size());
            assertTrue(subs.stream().anyMatch(t -> t.external() && t.selected()));
        } finally {
            mpv.close();
        }
    }

    private static int selectedTrackId(Mpv mpv, TrackType type) {
        return MpvProps.getTrackList(mpv).stream()
                .filter(t -> t.type() == type && t.selected())
                .findFirst()
                .orElseThrow()
                .id();
    }
}
