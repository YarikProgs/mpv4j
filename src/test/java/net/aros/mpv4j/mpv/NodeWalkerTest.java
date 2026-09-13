package net.aros.mpv4j.mpv;

import net.aros.mpv4j.TestMedia;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static net.aros.mpv4j.mpv.MpvError.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class NodeWalkerTest {

    @Test
    void genericPropertyAccess() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, mpv.initialize());

            var playlist = MpvProps.getProperty(mpv, "playlist", node -> new Object() {
                final MpvFormat format = node.format();
                final int size = node.size();
            });
            assertNotNull(playlist);
            assertEquals(MpvFormat.NODE_ARRAY, playlist.format);
            assertEquals(0, playlist.size);

            assertNull(MpvProps.getProperty(mpv, "definitely-not-a-property", node -> node));
        } finally {
            mpv.close();
        }
    }

    @Test
    void trackListViaNodeWalker() {
        Path media = TestMedia.multiTrackMkv();
        assumeTrue(media != null, "ffmpeg not available");

        Mpv mpv = Mpv.create();
        try {
            MpvOps.setOptionString(mpv, "vo", "null");
            MpvOps.setOptionString(mpv, "ao", "null");
            assertEquals(SUCCESS, mpv.initialize());
            assertEquals(SUCCESS, MpvCmds.command(mpv, "loadfile", media.toString()));
            TestMedia.waitForFileLoaded(mpv);

            var snapshot = MpvProps.getProperty(mpv, "track-list", node -> new Object() {
                final MpvFormat format = node.format();
                final int size = node.size();
                final List<TrackInfo> tracks = new java.util.ArrayList<>();
                { for (int i = 0; i < size; i++) tracks.add(readTrack(node.valueAt(i))); }

                TrackInfo readTrack(MpvNode entry) {
                    return new TrackInfo(
                            (int) entry.get("id").asInt64(),
                            TrackType.of(entry.get("type").asString()),
                            entry.get("title") == null ? null : entry.get("title").asString(),
                            entry.get("lang") == null ? null : entry.get("lang").asString(),
                            entry.get("codec") == null ? null : entry.get("codec").asString(),
                            entry.get("selected") != null && entry.get("selected").asFlag(),
                            entry.get("default") != null && entry.get("default").asFlag(),
                            entry.get("forced") != null && entry.get("forced").asFlag(),
                            entry.get("external") != null && entry.get("external").asFlag(),
                            entry.get("external-filename") == null ? null : entry.get("external-filename").asString());
                }
            });
            assertNotNull(snapshot);
            assertEquals(MpvFormat.NODE_ARRAY, snapshot.format);
            assertEquals(5, snapshot.size);

            List<TrackInfo> audios = snapshot.tracks.stream().filter(t -> t.type() == TrackType.AUDIO).toList();
            assertEquals(2, audios.size());
            assertEquals(1, audios.get(0).id());
            assertEquals("ger", audios.get(0).lang());
            assertTrue(audios.get(0).selected());
            assertEquals("eng", audios.get(1).lang());

            List<TrackInfo> subs = snapshot.tracks.stream().filter(t -> t.type() == TrackType.SUB).toList();
            assertEquals(2, subs.size());
            assertEquals("rus", subs.get(0).lang());
            assertTrue(subs.stream().filter(TrackInfo::selected).count() <= 1);

            assertEquals(1, snapshot.tracks.stream().filter(t -> t.type() == TrackType.VIDEO).count());
        } finally {
            mpv.close();
        }
    }

    @Test
    void mapKeysAndMissingFields() {
        Path media = TestMedia.multiTrackMkv();
        assumeTrue(media != null, "ffmpeg not available");

        Mpv mpv = Mpv.create();
        try {
            MpvOps.setOptionString(mpv, "vo", "null");
            MpvOps.setOptionString(mpv, "ao", "null");
            assertEquals(SUCCESS, mpv.initialize());
            assertEquals(SUCCESS, MpvCmds.command(mpv, "loadfile", media.toString()));
            TestMedia.waitForFileLoaded(mpv);

            List<TrackInfo> tracks = MpvProps.getTrackList(mpv);
            TrackInfo video = tracks.stream().filter(t -> t.type() == TrackType.VIDEO).findFirst().orElseThrow();
            assertNull(video.lang());
            assertNull(video.title());

            TrackInfo sub = tracks.stream().filter(t -> t.type() == TrackType.SUB).findFirst().orElseThrow();
            assertNotNull(sub.codec());
        } finally {
            mpv.close();
        }
    }

    @Test
    void typedReadsRejectWrongFormat() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, mpv.initialize());
            assertThrows(IllegalStateException.class, () ->
                    MpvProps.getProperty(mpv, "playlist", node -> node.asString()));
        } finally {
            mpv.close();
        }
    }
}
