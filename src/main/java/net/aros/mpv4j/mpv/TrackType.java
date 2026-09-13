package net.aros.mpv4j.mpv;

public enum TrackType {
    AUDIO,
    VIDEO,
    SUB;

    static TrackType of(String value) {
        if (value == null) return null;
        return switch (value) {
            case "audio" -> AUDIO;
            case "video" -> VIDEO;
            case "sub" -> SUB;
            default -> null;
        };
    }
}
