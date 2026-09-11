package net.aros.mpv4j.mpv;

public enum MpvError {
    SUCCESS(0),
    EVENT_QUEUE_FULL(-1),
    NOMEM(-2),
    UNINITIALIZED(-3),
    INVALID_PARAMETER(-4),
    OPTION_NOT_FOUND(-5),
    OPTION_FORMAT(-6),
    OPTION_ERROR(-7),
    PROPERTY_NOT_FOUND(-8),
    PROPERTY_FORMAT(-9),
    PROPERTY_UNAVAILABLE(-10),
    PROPERTY_ERROR(-11),
    COMMAND(-12),
    LOADING_FAILED(-13),
    AO_INIT_FAILED(-14),
    VO_INIT_FAILED(-15),
    NOTHING_TO_PLAY(-16),
    UNKNOWN_FORMAT(-17),
    UNSUPPORTED(-18),
    NOT_IMPLEMENTED(-19),
    GENERIC(-20),
    UNKNOWN(Integer.MIN_VALUE);

    private static final MpvError[] LOOKUP = new MpvError[-GENERIC.code + 1];

    static {
        for (MpvError error : values()) {
            if (error.code >= GENERIC.code) LOOKUP[-error.code] = error;
        }
    }

    public final int code;

    MpvError(int code) {
        this.code = code;
    }

    public static MpvError of(int code) {
        if (code >= 0) return SUCCESS;
        return code >= GENERIC.code ? LOOKUP[-code] : UNKNOWN;
    }
}
