package net.aros.mpv4j.mpv;

import net.aros.mpv4j.raw.LibMpv;
import org.jetbrains.annotations.NotNull;


public final class MpvOps {

    // ----- standard options -----

    public enum AutoLoadMode {
        DISABLED("no"),
        EXACT("exact"),
        FUZZY("fuzzy"),
        ALL("all");

        public final String code;

        AutoLoadMode(String code) {
            this.code = code;
        }
    }

    public static MpvError subAutoLoad(Mpv mpv, AutoLoadMode mode) {
        return setOptionString(mpv, "sub-auto", mode.code);
    }

    public static MpvError audioAutoLoad(Mpv mpv, AutoLoadMode mode) {
        return setOptionString(mpv, "audio-file-auto", mode.code);
    }

    public static MpvError subLanguages(Mpv mpv, String... codes) {
        return setOptionString(mpv, "slang", String.join(",", codes));
    }

    public static MpvError audioLanguages(Mpv mpv, String... codes) {
        return setOptionString(mpv, "alang", String.join(",", codes));
    }

    public static MpvError hwdec(Mpv mpv, String mode) {
        return setOptionString(mpv, "hwdec", mode);
    }

    public static MpvError vo(Mpv mpv, String mode) {
        return setOptionString(mpv, "vo", mode);
    }

    // ----- internal -----

    private static String trackCommand(TrackType type, String action) {
        return switch (type) {
            case AUDIO -> "audio-" + action;
            case VIDEO -> "video-" + action;
            case SUB -> "sub-" + action;
        };
    }

    public static MpvError setOptionString(@NotNull Mpv mpv, String name, String value) {
        return MpvError.of(LibMpv.mpv_set_option_string(mpv.raw(), name, value));
    }

    public static MpvError command(@NotNull Mpv mpv, String... args) {
        return MpvError.of(LibMpv.mpv_command(mpv.raw(), args));
    }

    public static MpvError commandString(@NotNull Mpv mpv, String command) {
        return MpvError.of(LibMpv.mpv_command_string(mpv.raw(), command));
    }

    public static MpvError commandAsync(@NotNull Mpv mpv, long replyUserdata, String... args) {
        return MpvError.of(LibMpv.mpv_command_async(mpv.raw(), replyUserdata, args));
    }

    public static void abortAsyncCommand(@NotNull Mpv mpv, long replyUserdata) {
        LibMpv.mpv_abort_async_command(mpv.raw(), replyUserdata);
    }

    private MpvOps() {
    }
}
