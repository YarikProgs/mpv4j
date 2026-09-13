package net.aros.mpv4j.mpv;

public record TrackInfo(
        int id,
        TrackType type,
        String title,
        String lang,
        String codec,
        boolean selected,
        boolean isDefault,
        boolean forced,
        boolean external,
        String externalFilename
) {
}
