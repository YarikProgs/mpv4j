package net.aros.mpv4j.mpv;

import net.aros.mpv4j.TestMedia;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static net.aros.mpv4j.mpv.MpvError.SUCCESS;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TrackOpsTest {

    @Test
    void addExternalTrackWithMetadata() throws Exception {
        Mpv mpv = openedPlayer();
        try {
            Path srt = Files.writeString(Files.createTempFile("mpv4j-fra", ".srt"),
                    "1\n00:00:00,000 --> 00:00:09,000\nbonjour\n");

            assertEquals(SUCCESS, MpvCmds.addExternalTrack(mpv, TrackType.SUB, srt, true, "Мой перевод", "fra"));

            TrackInfo added = MpvProps.getTrackList(mpv).stream()
                    .filter(t -> t.type() == TrackType.SUB && t.external())
                    .findFirst()
                    .orElseThrow();
            assertEquals("Мой перевод", added.title());
            assertEquals("fra", added.lang());
            assertTrue(added.selected());
        } finally {
            mpv.close();
        }
    }

    @Test
    void removeTrack() throws Exception {
        Mpv mpv = openedPlayer();
        try {
            Path srt = Files.writeString(Files.createTempFile("mpv4j-rem", ".srt"),
                    "1\n00:00:00,000 --> 00:00:09,000\ntemp\n");
            assertEquals(SUCCESS, MpvCmds.addExternalTrack(mpv, TrackType.SUB, srt, true));

            TrackInfo external = externalSub(mpv);
            assertEquals(SUCCESS, MpvCmds.removeTrack(mpv, external));

            List<TrackInfo> subs = MpvProps.getTrackList(mpv).stream()
                    .filter(t -> t.type() == TrackType.SUB).toList();
            assertEquals(2, subs.size());
            assertTrue(subs.stream().noneMatch(TrackInfo::external));
        } finally {
            mpv.close();
        }
    }

    @Test
    void reloadTrack() throws Exception {
        Mpv mpv = openedPlayer();
        try {
            Path srt = Files.writeString(Files.createTempFile("mpv4j-rel", ".srt"),
                    "1\n00:00:00,000 --> 00:00:09,000\nv1\n");
            assertEquals(SUCCESS, MpvCmds.addExternalTrack(mpv, TrackType.SUB, srt, true));

            TrackInfo external = externalSub(mpv);
            Files.writeString(srt, "1\n00:00:00,000 --> 00:00:09,000\nv2\n");
            assertEquals(SUCCESS, MpvCmds.reloadTrack(mpv, external));

            assertNotNull(externalSub(mpv), "reloaded track must stay in track-list");
        } finally {
            mpv.close();
        }
    }

    @Test
    void addExternalAudio() throws Exception {
        Path media = TestMedia.plainVideo();
        assumeTrue(media != null, "ffmpeg not available");

        Mpv mpv = Mpv.create();
        try {
            MpvOps.setOptionString(mpv, "vo", "null");
            MpvOps.setOptionString(mpv, "ao", "null");
            assertEquals(SUCCESS, mpv.initialize());
            assertEquals(SUCCESS, MpvCmds.loadfile(mpv, media.toString(), MpvCmds.LoadfileMode.REPLACE));
            TestMedia.waitForFileLoaded(mpv);

            Path audio = generateSilentMka();
            assumeTrue(audio != null, "ffmpeg not available");
            assertEquals(SUCCESS, MpvCmds.addExternalTrack(mpv, TrackType.AUDIO, audio, false, "Commentary", "jpn"));

            TrackInfo added = MpvProps.getTrackList(mpv).stream()
                    .filter(t -> t.type() == TrackType.AUDIO && t.external())
                    .findFirst()
                    .orElseThrow();
            assertEquals("Commentary", added.title());
            assertEquals("jpn", added.lang());
            assertFalse(added.selected());
        } finally {
            mpv.close();
        }
    }

    @Test
    void timingAndAppearanceProperties() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, mpv.initialize());

            assertEquals(SUCCESS, MpvProps.subDelay(mpv, -1.5));
            assertEquals(-1.5, MpvProps.getPropertyDouble(mpv, "sub-delay"));

            assertEquals(SUCCESS, MpvProps.audioDelay(mpv, 0.25));
            assertEquals(0.25, MpvProps.getPropertyDouble(mpv, "audio-delay"));

            assertEquals(SUCCESS, MpvProps.subScale(mpv, 1.5));
            assertEquals(1.5, MpvProps.getPropertyDouble(mpv, "sub-scale"));

            assertEquals(SUCCESS, MpvProps.subPos(mpv, 20));
            assertEquals(20L, MpvProps.getPropertyInt64(mpv, "sub-pos"));
        } finally {
            mpv.close();
        }
    }

    @Test
    void autoDiscoveryAndLanguagePreferences() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, MpvOps.subAutoLoad(mpv, MpvOps.AutoLoadMode.FUZZY));
            assertEquals(SUCCESS, mpv.initialize());
            assertEquals("fuzzy", MpvProps.getPropertyString(mpv, "sub-auto"));

            assertEquals(SUCCESS, MpvOps.subLanguages(mpv, "ru", "eng"));
            assertEquals("ru,eng", MpvProps.getPropertyString(mpv, "slang"));

            assertEquals(SUCCESS, MpvOps.audioLanguages(mpv, "ja", "ger"));
            assertEquals("ja,ger", MpvProps.getPropertyString(mpv, "alang"));
        } finally {
            mpv.close();
        }
    }

    @Test
    void externalAudioAutoDiscovery() {
        Path dir = TestMedia.trackTrioDir();
        assumeTrue(dir != null, "ffmpeg not available");
        Path media = dir.resolve("trio.mkv");

        Mpv mpv = openedPlayerFor(media);
        try {
            assertTrue(MpvProps.getTrackList(mpv).stream()
                            .noneMatch(t -> t.type() == TrackType.AUDIO && t.external()),
                    "external audio must not be discovered with audio-file-auto=no (default)");
        } finally {
            mpv.close();
        }

        Mpv mpvAll = Mpv.create();
        try {
            MpvOps.setOptionString(mpvAll, "vo", "null");
            MpvOps.setOptionString(mpvAll, "ao", "null");
            assertEquals(SUCCESS, MpvOps.audioAutoLoad(mpvAll, MpvOps.AutoLoadMode.ALL));
            assertEquals(SUCCESS, mpvAll.initialize());
            assertEquals(SUCCESS, MpvCmds.loadfile(mpvAll, media.toString(), MpvCmds.LoadfileMode.REPLACE));
            TestMedia.waitForFileLoaded(mpvAll);

            TrackInfo mka = MpvProps.getTrackList(mpvAll).stream()
                    .filter(t -> t.type() == TrackType.AUDIO && t.external())
                    .findFirst()
                    .orElseThrow();
            assertTrue(mka.externalFilename() == null || mka.externalFilename().endsWith("trio.mka"));
        } finally {
            mpvAll.close();
        }
    }

    private static Mpv openedPlayer() {
        Path media = TestMedia.multiTrackMkv();
        assumeTrue(media != null, "ffmpeg not available");
        return openedPlayerFor(media);
    }

    private static Mpv openedPlayerFor(Path media) {
        Mpv mpv = Mpv.create();
        MpvOps.setOptionString(mpv, "vo", "null");
        MpvOps.setOptionString(mpv, "ao", "null");
        assertEquals(SUCCESS, mpv.initialize());
        assertEquals(SUCCESS, MpvCmds.loadfile(mpv, media.toString(), MpvCmds.LoadfileMode.REPLACE));
        TestMedia.waitForFileLoaded(mpv);
        return mpv;
    }

    private static TrackInfo externalSub(Mpv mpv) {
        return MpvProps.getTrackList(mpv).stream()
                .filter(t -> t.type() == TrackType.SUB && t.external())
                .findFirst()
                .orElseThrow();
    }

    private static Path generateSilentMka() {
        try {
            Path out = Files.createTempFile("mpv4j-silent", ".mka");
            Process process = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error",
                    "-f", "lavfi", "-i", "anullsrc=r=44100:cl=stereo:duration=10",
                    "-c:a", "aac", out.toString()).start();
            if (process.waitFor() != 0) throw new IllegalStateException("ffmpeg failed");
            return out;
        } catch (Exception e) {
            return null;
        }
    }
}
