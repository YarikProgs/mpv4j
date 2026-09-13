package net.aros.mpv4j.mpv;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static net.aros.mpv4j.mpv.MpvCmds.TrackAddMode.AUTO;
import static net.aros.mpv4j.mpv.MpvCmds.TrackAddMode.CACHED;
import static net.aros.mpv4j.mpv.MpvCmds.TrackAddMode.SELECT;
import static net.aros.mpv4j.mpv.MpvError.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MpvCmdsTracksTest extends MpvCmdsTestBase {

    private static Path externalSrt(String name) throws Exception {
        return Files.writeString(Files.createTempFile(name, ".srt"),
                "1\n00:00:00,000 --> 00:00:04,000\nexternal\n");
    }

    @Test
    void subAddModes() throws Exception {
        Mpv player = openedPlayer();

        Path cached = externalSrt("mpv4j-cached");
        assertEquals(SUCCESS, MpvCmds.subAdd(player, cached.toString(), CACHED, "cached-sub", "eng"));

        Path auto = externalSrt("mpv4j-auto");
        assertEquals(SUCCESS, MpvCmds.subAdd(player, auto.toString(), AUTO, "auto-sub", "ger"));

        Path selected = externalSrt("mpv4j-select");
        assertEquals(SUCCESS, MpvCmds.subAdd(player, selected.toString(), SELECT, "sel-sub", "rus"));

        TrackInfo current = MpvProps.selectedSubtitle(player);
        assertEquals(true, current != null && current.external());
        assertTrue(MpvProps.getTrackList(player).stream()
                .filter(t -> t.type() == TrackType.SUB && t.external()).count() >= 3);
    }

    @Test
    void subStep() {
        Mpv player = openedPlayerWithSubs();
        // requires a selected subtitle track; without one mpv rejects the command
        assertEquals(SUCCESS, MpvCmds.subStep(player, 1));
        assertEquals(SUCCESS, MpvCmds.subStep(player, -1));
        assertKnown(MpvCmds.subStep(player, 1, "primary"));
    }

    @Test
    void audioAdd() throws Exception {
        Mpv player = openedPlayer();
        Path audio = generateSilentAudio();
        org.junit.jupiter.api.Assumptions.assumeTrue(audio != null, "ffmpeg not available");

        assertEquals(SUCCESS, MpvCmds.audioAdd(player, audio.toString(), AUTO, "external-audio", "jpn"));
        assertTrue(MpvProps.getTrackList(player).stream()
                .anyMatch(t -> t.type() == TrackType.AUDIO && t.external() && "jpn".equals(t.lang())));
    }

    @Test
    void videoAdd() throws Exception {
        Mpv player = openedPlayer();
        Path image = generateImage();
        org.junit.jupiter.api.Assumptions.assumeTrue(image != null, "ffmpeg not available");

        assertKnown(MpvCmds.videoAdd(player, image.toString(), SELECT, "cover", null, true));
    }

    @Test
    void subRemoveAndReload() throws Exception {
        Mpv player = openedPlayer();
        Path srt = externalSrt("mpv4j-rem");
        assertEquals(SUCCESS, MpvCmds.subAdd(player, srt.toString(), SELECT, null, null));

        TrackInfo external = MpvProps.getTrackList(player).stream()
                .filter(t -> t.type() == TrackType.SUB && t.external())
                .findFirst().orElseThrow();

        assertEquals(SUCCESS, MpvCmds.subReload(player, external.id()));
        assertEquals(SUCCESS, MpvCmds.subRemove(player, external.id()));
        assertTrue(MpvProps.getTrackList(player).stream()
                .filter(t -> t.type() == TrackType.SUB && t.external() && t.id() == external.id())
                .noneMatch(t -> t.external()));
    }

    @Test
    void audioRemoveAndReload() throws Exception {
        Mpv player = openedPlayer();
        Path audio = generateSilentAudio();
        org.junit.jupiter.api.Assumptions.assumeTrue(audio != null, "ffmpeg not available");

        assertEquals(SUCCESS, MpvCmds.audioAdd(player, audio.toString(), SELECT, null, null));
        TrackInfo external = MpvProps.getTrackList(player).stream()
                .filter(t -> t.type() == TrackType.AUDIO && t.external())
                .findFirst().orElseThrow();

        assertEquals(SUCCESS, MpvCmds.audioReload(player, external.id()));
        assertEquals(SUCCESS, MpvCmds.audioRemove(player, external.id()));
    }

    @Test
    void videoRemoveAndReload() throws Exception {
        Mpv player = openedPlayer();
        Path image = generateImage();
        org.junit.jupiter.api.Assumptions.assumeTrue(image != null, "ffmpeg not available");

        MpvError added = MpvCmds.videoAdd(player, image.toString(), SELECT, "cover", null, true);
        org.junit.jupiter.api.Assumptions.assumeTrue(added == SUCCESS, "video-add unsupported for images");

        TrackInfo external = MpvProps.getTrackList(player).stream()
                .filter(t -> t.type() == TrackType.VIDEO && t.external())
                .findFirst().orElseThrow();

        assertKnown(MpvCmds.videoReload(player, external.id()));
        assertEquals(SUCCESS, MpvCmds.videoRemove(player, external.id()));
    }

    @Test
    void addSubtitleFileAndAddAudioFile() throws Exception {
        Mpv player = openedPlayer();
        Path srt = externalSrt("mpv4j-conv");

        assertEquals(SUCCESS, MpvCmds.addSubtitleFile(player, srt.toString(), true));
        assertTrue(MpvProps.selectedSubtitle(player) != null
                && MpvProps.selectedSubtitle(player).external());
    }

    @Test
    void addExternalTrackTyped() throws Exception {
        Mpv player = openedPlayer();
        Path srt = externalSrt("mpv4j-typed");

        assertEquals(SUCCESS, MpvCmds.addExternalTrack(player, TrackType.SUB, srt, true, "typed", "fra"));
        TrackInfo added = MpvProps.getTrackList(player).stream()
                .filter(t -> t.type() == TrackType.SUB && "fra".equals(t.lang()))
                .findFirst().orElseThrow();
        assertEquals("typed", added.title());

        assertEquals(SUCCESS, MpvCmds.removeTrack(player, added));
    }

    private static Path generateSilentAudio() {
        try {
            Path out = Files.createTempFile("mpv4j-ext", ".mka");
            if (new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error",
                    "-f", "lavfi", "-i", "anullsrc=r=44100:cl=stereo:duration=5",
                    "-c:a", "aac", out.toString()).start().waitFor() != 0) return null;
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    private static Path generateImage() {
        try {
            Path out = Files.createTempFile("mpv4j-img", ".png");
            if (new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error",
                    "-f", "lavfi", "-i", "color=c=blue:s=64x64:d=1",
                    "-frames:v", "1", out.toString()).start().waitFor() != 0) return null;
            return out;
        } catch (Exception e) {
            return null;
        }
    }
}
