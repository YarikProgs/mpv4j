package net.aros.mpv4j;

import net.aros.mpv4j.mpv.Mpv;
import net.aros.mpv4j.mpv.MpvEvent;
import net.aros.mpv4j.mpv.MpvEventId;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public final class TestMedia {
    private static Path multiTrackMkv;
    private static Path plainVideo;
    private static Path trackTrioDir;

    private TestMedia() {
    }

    public static Path multiTrackMkv() {
        if (multiTrackMkv == null) multiTrackMkv = generate(false);
        return multiTrackMkv;
    }

    public static Path plainVideo() {
        if (plainVideo == null) plainVideo = generate(true);
        return plainVideo;
    }

    /** Directory containing trio.mkv, trio.mka and trio.srt sharing the same file name stem. */
    public static Path trackTrioDir() {
        if (trackTrioDir != null) return trackTrioDir;
        try {
            Path dir = Files.createTempDirectory("mpv4j-trio");
            Path video = dir.resolve("trio.mkv");
            Path audio = dir.resolve("trio.mka");
            Files.writeString(dir.resolve("trio.srt"),
                    "1\n00:00:00,000 --> 00:00:04,000\nhello\n");
            Process videoProcess = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error",
                    "-f", "lavfi", "-i", "testsrc2=size=320x240:rate=15:duration=5",
                    "-c:v", "libx264", "-preset", "ultrafast", "-pix_fmt", "yuv420p", video.toString()).start();
            if (videoProcess.waitFor() != 0) return null;
            Process audioProcess = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error",
                    "-f", "lavfi", "-i", "sine=frequency=440:duration=5",
                    "-c:a", "aac", audio.toString()).start();
            if (audioProcess.waitFor() != 0) return null;
            trackTrioDir = dir;
            return dir;
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return null;
        }
    }

    public static void waitForFileLoaded(Mpv mpv) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            MpvEvent event = mpv.waitForEvent(0.5);
            if (event.id() == MpvEventId.FILE_LOADED) return;
        }
        assertNotNull(null, "no MPV_EVENT_FILE_LOADED received");
    }

    private static Path generate(boolean videoOnly) {
        try {
            Path dir = Files.createTempDirectory("mpv4j-test-media");
            Path out = dir.resolve(videoOnly ? "video.mp4" : "multitrack.mkv");
            Path sub1 = dir.resolve("rus.srt");
            Path sub2 = dir.resolve("eng.srt");
            Files.writeString(sub1, "1\n00:00:00,000 --> 00:00:09,000\nпривет\n");
            Files.writeString(sub2, "1\n00:00:00,000 --> 00:00:09,000\nhello\n");

            ProcessBuilder pb = videoOnly
                    ? new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error",
                    "-f", "lavfi", "-i", "testsrc2=size=320x240:rate=15:duration=10",
                    "-c:v", "libx264", "-preset", "ultrafast", "-pix_fmt", "yuv420p", out.toString())
                    : new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error",
                    "-f", "lavfi", "-i", "testsrc2=size=320x240:rate=15:duration=10",
                    "-f", "lavfi", "-i", "sine=frequency=440:duration=10",
                    "-f", "lavfi", "-i", "sine=frequency=880:duration=10",
                    "-i", sub1.toString(), "-i", sub2.toString(),
                    "-map", "0:v", "-map", "1:a", "-map", "2:a", "-map", "3:s", "-map", "4:s",
                    "-metadata:s:a:0", "language=ger", "-metadata:s:a:1", "language=eng",
                    "-metadata:s:s:0", "language=rus", "-metadata:s:s:1", "language=eng",
                    "-c:v", "libx264", "-preset", "ultrafast", "-c:a", "aac", "-c:s", "srt",
                    out.toString());
            Process process = pb.start();
            if (process.waitFor() != 0) throw new IllegalStateException("ffmpeg failed for " + out);
            return out;
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return null;
        }
    }
}
