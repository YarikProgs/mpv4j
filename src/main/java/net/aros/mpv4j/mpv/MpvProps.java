package net.aros.mpv4j.mpv;

import net.aros.mpv4j.raw.LibMpv;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class MpvProps {

    // ----- playback -----

    public static MpvError paused(Mpv mpv, boolean pause) {
        return setProperty(mpv, "pause", pause);
    }

    public static Boolean paused(Mpv mpv) {
        return getPropertyFlag(mpv, "pause");
    }

    public static MpvError volume(Mpv mpv, double volume) {
        return setProperty(mpv, "volume", volume);
    }

    public static Double volume(Mpv mpv) {
        return getPropertyDouble(mpv, "volume");
    }

    public static MpvError muted(Mpv mpv, boolean mute) {
        return setProperty(mpv, "mute", mute);
    }

    public static Boolean muted(Mpv mpv) {
        return getPropertyFlag(mpv, "mute");
    }

    public static MpvError speed(Mpv mpv, double speed) {
        return setProperty(mpv, "speed", speed);
    }

    public static Double speed(Mpv mpv) {
        return getPropertyDouble(mpv, "speed");
    }

    public static Double playbackTime(Mpv mpv) {
        return getPropertyDouble(mpv, "time-pos");
    }

    public static MpvError playbackTime(Mpv mpv, double seconds) {
        return setProperty(mpv, "time-pos", seconds);
    }

    public static Double duration(Mpv mpv) {
        return getPropertyDouble(mpv, "duration");
    }

    public static Boolean eofReached(Mpv mpv) {
        return getPropertyFlag(mpv, "eof-reached");
    }

    public static MpvError fullscreen(Mpv mpv, boolean fullscreen) {
        return setProperty(mpv, "fullscreen", fullscreen);
    }

    public static Boolean fullscreen(Mpv mpv) {
        return getPropertyFlag(mpv, "fullscreen");
    }

    public enum Rotation {
        NONE(0),
        DEGREES_90(90),
        DEGREES_180(180),
        DEGREES_270(270);

        public final int degrees;

        Rotation(int degrees) {
            this.degrees = degrees;
        }
    }

    public static MpvError rotate(Mpv mpv, Rotation rotation) {
        return setProperty(mpv, "video-rotate", rotation.degrees);
    }

    public static Integer rotate(Mpv mpv) {
        Long degrees = getPropertyInt64(mpv, "video-rotate");
        return degrees == null ? null : degrees.intValue();
    }

    // ----- tracks -----

    public static MpvError selectAudio(Mpv mpv, int id) {
        return setPropertyString(mpv, "aid", Integer.toString(id));
    }

    public static MpvError selectSubtitle(Mpv mpv, int id) {
        return setPropertyString(mpv, "sid", Integer.toString(id));
    }

    public static MpvError disableAudio(Mpv mpv) {
        return setPropertyString(mpv, "aid", "no");
    }

    public static MpvError disableSubtitles(Mpv mpv) {
        return setPropertyString(mpv, "sid", "no");
    }

    public static TrackInfo selectedAudio(Mpv mpv) {
        return selectedTrack(mpv, TrackType.AUDIO);
    }

    public static TrackInfo selectedVideo(Mpv mpv) {
        return selectedTrack(mpv, TrackType.VIDEO);
    }

    public static TrackInfo selectedSubtitle(Mpv mpv) {
        return selectedTrack(mpv, TrackType.SUB);
    }

    // ----- subtitle/audio timing and appearance -----

    public static MpvError subDelay(Mpv mpv, double seconds) {
        return setProperty(mpv, "sub-delay", seconds);
    }

    public static Double subDelay(Mpv mpv) {
        return getPropertyDouble(mpv, "sub-delay");
    }

    public static MpvError audioDelay(Mpv mpv, double seconds) {
        return setProperty(mpv, "audio-delay", seconds);
    }

    public static Double audioDelay(Mpv mpv) {
        return getPropertyDouble(mpv, "audio-delay");
    }

    public static MpvError subScale(Mpv mpv, double scale) {
        return setProperty(mpv, "sub-scale", scale);
    }

    public static Double subScale(Mpv mpv) {
        return getPropertyDouble(mpv, "sub-scale");
    }

    public static MpvError subPos(Mpv mpv, int percent) {
        return setProperty(mpv, "sub-pos", percent);
    }

    public static Integer subPos(Mpv mpv) {
        Long percent = getPropertyInt64(mpv, "sub-pos");
        return percent == null ? null : percent.intValue();
    }

    // ----- lists -----

    public static List<TrackInfo> getTrackList(Mpv mpv) {
        List<TrackInfo> tracks = getProperty(mpv, "track-list", MpvProps::asTrackList);
        return tracks == null ? List.of() : tracks;
    }

    public static List<String> getShaders(Mpv mpv) {
        List<String> shaders = getProperty(mpv, "glsl-shaders", MpvProps::asStringList);
        return shaders == null ? List.of() : shaders;
    }

    // ----- generic access -----

    public static MpvError setPropertyString(Mpv mpv, String name, String value) {
        return MpvError.of(LibMpv.mpv_set_property_string(mpv.raw(), name, value));
    }

    public static MpvError setProperty(Mpv mpv, String name, boolean value) {
        try (Arena arena = Arena.ofConfined()) {
            return MpvError.of(LibMpv.mpv_set_property(
                    mpv.raw(), name, MpvFormat.FLAG.code, arena.allocateFrom(ValueLayout.JAVA_INT, value ? 1 : 0)));
        }
    }

    public static MpvError setProperty(Mpv mpv, String name, long value) {
        try (Arena arena = Arena.ofConfined()) {
            return MpvError.of(LibMpv.mpv_set_property(
                    mpv.raw(), name, MpvFormat.INT64.code, arena.allocateFrom(ValueLayout.JAVA_LONG, value)));
        }
    }

    public static MpvError setProperty(Mpv mpv, String name, double value) {
        try (Arena arena = Arena.ofConfined()) {
            return MpvError.of(LibMpv.mpv_set_property(
                    mpv.raw(), name, MpvFormat.DOUBLE.code, arena.allocateFrom(ValueLayout.JAVA_DOUBLE, value)));
        }
    }

    public static MpvError delProperty(Mpv mpv, String name) {
        return MpvError.of(LibMpv.mpv_del_property(mpv.raw(), name));
    }

    public static String getPropertyString(Mpv mpv, String name) {
        MemorySegment value = LibMpv.mpv_get_property_string(mpv.raw(), name);
        return value.address() == 0 ? null : value.reinterpret(Long.MAX_VALUE).getString(0);
    }

    public static Boolean getPropertyFlag(Mpv mpv, String name) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = arena.allocate(ValueLayout.JAVA_INT);
            if (LibMpv.mpv_get_property(mpv.raw(), name, MpvFormat.FLAG.code, out) != LibMpv.MPV_ERROR_SUCCESS) return null;
            return out.get(ValueLayout.JAVA_INT, 0) != 0;
        }
    }

    public static Long getPropertyInt64(Mpv mpv, String name) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = arena.allocate(ValueLayout.JAVA_LONG);
            if (LibMpv.mpv_get_property(mpv.raw(), name, MpvFormat.INT64.code, out) != LibMpv.MPV_ERROR_SUCCESS) return null;
            return out.get(ValueLayout.JAVA_LONG, 0);
        }
    }

    public static Double getPropertyDouble(Mpv mpv, String name) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment out = arena.allocate(ValueLayout.JAVA_DOUBLE);
            if (LibMpv.mpv_get_property(mpv.raw(), name, MpvFormat.DOUBLE.code, out) != LibMpv.MPV_ERROR_SUCCESS) return null;
            return out.get(ValueLayout.JAVA_DOUBLE, 0);
        }
    }

    public static <T> T getProperty(Mpv mpv, String name, Function<MpvNode, ? extends T> mapper) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment node = arena.allocate(LibMpv.MPV_NODE_LAYOUT);
            if (LibMpv.mpv_get_property(mpv.raw(), name, MpvFormat.NODE.code, node) != LibMpv.MPV_ERROR_SUCCESS) return null;
            try {
                return mapper.apply(new MpvNode(node));
            } finally {
                LibMpv.mpv_free_node_contents(node);
            }
        }
    }

    // ----- internal -----

    private static TrackInfo selectedTrack(Mpv mpv, TrackType type) {
        return getTrackList(mpv).stream()
                .filter(t -> t.type() == type && t.selected())
                .findFirst()
                .orElse(null);
    }

    private static List<String> asStringList(MpvNode node) {
        if (node.format() != MpvFormat.NODE_ARRAY) return List.of();
        int count = node.size();
        List<String> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) out.add(node.valueAt(i).asString());
        return out;
    }

    private static List<TrackInfo> asTrackList(MpvNode node) {
        if (node.format() != MpvFormat.NODE_ARRAY) return List.of();
        int count = node.size();
        List<TrackInfo> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            MpvNode entry = node.valueAt(i);
            MpvNode id = entry.get("id");
            if (id == null) continue;
            out.add(new TrackInfo(
                    (int) id.asInt64(),
                    TrackType.of(string(entry, "type")),
                    string(entry, "title"),
                    string(entry, "lang"),
                    string(entry, "codec"),
                    flag(entry, "selected"),
                    flag(entry, "default"),
                    flag(entry, "forced"),
                    flag(entry, "external"),
                    string(entry, "external-filename")));
        }
        return out;
    }

    private static String string(MpvNode map, String key) {
        MpvNode value = map.get(key);
        return value == null ? null : value.asString();
    }

    private static boolean flag(MpvNode map, String key) {
        MpvNode value = map.get(key);
        return value != null && value.asFlag();
    }

    private MpvProps() {
    }
}
