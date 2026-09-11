package net.aros.mpv4j.mpv;

public enum MpvFormat {
    NONE(0),
    STRING(1),
    OSD_STRING(2),
    FLAG(3),
    INT64(4),
    DOUBLE(5),
    NODE(6),
    NODE_ARRAY(7),
    NODE_MAP(8),
    BYTE_ARRAY(9);

    private static final MpvFormat[] LOOKUP = new MpvFormat[BYTE_ARRAY.code + 1];

    static {
        for (MpvFormat format : values()) LOOKUP[format.code] = format;
    }

    public final int code;

    MpvFormat(int code) {
        this.code = code;
    }

    public static MpvFormat of(int code) {
        return code >= 0 && code < LOOKUP.length ? LOOKUP[code] : null;
    }
}
