package net.aros.mpv4j.mpv;

import net.aros.mpv4j.raw.LibMpv;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

/**
 * Wrappers for every command from the mpv manual ("List of Input Commands").
 * Options are handled by {@link MpvOps}, properties by {@link MpvProps}.
 */
public final class MpvCmds {

    // ----- enums -----

    public enum SeekFlag {
        RELATIVE("relative"), ABSOLUTE("absolute"), ABSOLUTE_PERCENT("absolute-percent"),
        RELATIVE_PERCENT("relative-percent"), KEYFRAMES("keyframes"), EXACT("exact");

        public final String code;

        SeekFlag(String code) {
            this.code = code;
        }
    }

    public enum CycleDirection {
        UP("up"), DOWN("down");

        public final String code;

        CycleDirection(String code) {
            this.code = code;
        }
    }

    public enum PlaylistNextFlag {
        WEAK("weak"), FORCE("force");

        public final String code;

        PlaylistNextFlag(String code) {
            this.code = code;
        }
    }

    public enum LoadfileMode {
        REPLACE("replace"), APPEND("append"), APPEND_PLAY("append-play"),
        INSERT_NEXT("insert-next"), INSERT_NEXT_PLAY("insert-next-play");

        public final String code;

        LoadfileMode(String code) {
            this.code = code;
        }
    }

    public enum LoadlistMode {
        REPLACE("replace"), APPEND("append"), INSERT_AT("insert-at");

        public final String code;

        LoadlistMode(String code) {
            this.code = code;
        }
    }

    public enum TrackAddMode {
        SELECT("select"), AUTO("auto"), CACHED("cached");

        public final String code;

        TrackAddMode(String code) {
            this.code = code;
        }
    }

    public enum ScreenshotFlag {
        SUBTITLES("subtitles"), VIDEO("video"), WINDOW("window");

        public final String code;

        ScreenshotFlag(String code) {
            this.code = code;
        }
    }

    public enum FilterOp {
        SET("set"), ADD("add"), PREPEND("pre"), REMOVE("del"), TOGGLE("toggle"), CLR("clr");

        public final String code;

        FilterOp(String code) {
            this.code = code;
        }
    }

    public enum PlayIndexSpecial {
        CURRENT("current"), NONE("none");

        public final String code;

        PlayIndexSpecial(String code) {
            this.code = code;
        }
    }

    public record SubprocessResult(int exitStatus, boolean killedByUs, String stdout, String stderr) {
    }

    public record Screenshot(byte[] data, int width, int height, int stride, String format) {
    }

    // ----- playback control -----

    /**
     * Seeks to the given position. Default: relative (seconds from the current position).
     */
    public static MpvError seek(Mpv mpv, double target) {
        return command(mpv, "seek", Double.toString(target), "relative");
    }

    /**
     * Seeks using explicit flags, e.g. {@code SeekFlag.ABSOLUTE} (seconds from file start)
     * or {@code SeekFlag.ABSOLUTE_PERCENT} (0-100). Combine with EXACT/KEYFRAMES via "+".
     */
    public static MpvError seek(Mpv mpv, double target, SeekFlag... flags) {
        String[] args = new String[flags.length + 2];
        args[0] = "seek";
        args[1] = Double.toString(target);
        for (int i = 0; i < flags.length; i++) args[2 + i] = flags[i].code;
        return command(mpv, args);
    }

    /**
     * Undoes the last seek (or the marked position set by mark mode).
     */
    public static MpvError revertSeek(Mpv mpv) {
        return command(mpv, "revert-seek");
    }

    /**
     * Undoes the last seek; flags: "mark" marks the current position,
     * "mark-permanent" marks it persistently for the file.
     */
    public static MpvError revertSeek(Mpv mpv, String flags) {
        return command(mpv, "revert-seek", flags);
    }

    /**
     * Skips to the next (positive) or previous (negative) subtitle line.
     * Optional single flags argument combining values with "+", e.g. "primary+exact".
     */
    public static MpvError subSeek(Mpv mpv, int skip, String flags) {
        return flags == null ? command(mpv, "sub-seek", Integer.toString(skip))
                : command(mpv, "sub-seek", Integer.toString(skip), flags);
    }

    public static MpvError subSeek(Mpv mpv, int skip) {
        return command(mpv, "sub-seek", Integer.toString(skip));
    }

    /**
     * Pauses and steps forward one video frame (or the given number of frames).
     */
    public static MpvError frameStep(Mpv mpv, int frames) {
        return frames == 1 ? command(mpv, "frame-step") : command(mpv, "frame-step", Integer.toString(frames));
    }

    public static MpvError frameStep(Mpv mpv) {
        return command(mpv, "frame-step");
    }

    /**
     * Steps one frame backwards and pauses. Note: the manual allows a frames
     * count argument, but this libmpv build rejects it (accepts no arguments only).
     */
    public static MpvError frameBackStep(Mpv mpv, int frames) {
        return frames == 1 ? command(mpv, "frame-back-step") : command(mpv, "frame-back-step", Integer.toString(frames));
    }

    public static MpvError frameBackStep(Mpv mpv) {
        return command(mpv, "frame-back-step");
    }

    /**
     * Stops playback of the current file, keeping the player alive.
     */
    public static MpvError stop(Mpv mpv) {
        return command(mpv, "stop");
    }

    /**
     * Quits the player. The core sends {@link MpvEventId#SHUTDOWN} before dying.
     */
    public static MpvError quit(Mpv mpv) {
        return command(mpv, "quit");
    }

    public static MpvError quit(Mpv mpv, int code) {
        return command(mpv, "quit", Integer.toString(code));
    }

    /**
     * Like quit, but saves the current playback position for later resuming.
     */
    public static MpvError quitWatchLater(Mpv mpv) {
        return command(mpv, "quit-watch-later");
    }

    public static MpvError quitWatchLater(Mpv mpv, int code) {
        return command(mpv, "quit-watch-later", Integer.toString(code));
    }

    /**
     * Writes the watch-later config of the currently playing file without quitting.
     */
    public static MpvError writeWatchLaterConfig(Mpv mpv) {
        return command(mpv, "write-watch-later-config");
    }

    // ----- property commands -----

    /**
     * Sets a property to the given (string) value. Mostly redundant with {@link MpvProps}.
     */
    public static MpvError set(Mpv mpv, String name, String value) {
        return command(mpv, "set", name, value);
    }

    /**
     * Deletes a user-created property (user-data sub-properties).
     */
    public static MpvError del(Mpv mpv, String name) {
        return command(mpv, "del", name);
    }

    /**
     * Adds the value to a numeric property (default increment: 1).
     */
    public static MpvError add(Mpv mpv, String name, double value) {
        return command(mpv, "add", name, Double.toString(value));
    }

    /**
     * Multiplies a numeric property by the value.
     */
    public static MpvError multiply(Mpv mpv, String name, double value) {
        return command(mpv, "multiply", name, Double.toString(value));
    }

    /**
     * Seeks to an exact absolute position (seconds from file start).
     */
    public static MpvError seekTo(Mpv mpv, double seconds) {
        return command(mpv, "seek", Double.toString(seconds), "absolute+exact");
    }

    /**
     * Toggles pause via the "cycle pause" command.
     */
    public static MpvError togglePause(Mpv mpv) {
        return cycle(mpv, "pause");
    }

    /**
     * Switches to the next audio track (like the "#" key); goes to "no" after the last one.
     */
    public static MpvError cycleAudio(Mpv mpv) {
        return cycle(mpv, "aid");
    }

    /**
     * Switches to the next subtitle track (like the "j" key).
     */
    public static MpvError cycleSubtitles(Mpv mpv) {
        return cycle(mpv, "sid");
    }

    /**
     * Cycles a property through its values; direction defaults to "up".
     */
    public static MpvError cycle(Mpv mpv, String name, CycleDirection direction) {
        return direction == null
                ? command(mpv, "cycle", name)
                : command(mpv, "cycle", name, direction.code);
    }

    public static MpvError cycle(Mpv mpv, String name) {
        return command(mpv, "cycle", name);
    }

    /**
     * Applies an operation (append/remove/clr/...) to a list option, e.g. glsl-shaders.
     */
    public static MpvError changeList(Mpv mpv, String name, String operation, String value) {
        return command(mpv, "change-list", name, operation, value);
    }

    // ----- playlist -----

    /**
     * Goes to the next playlist entry. WEAK (default) does nothing at the last entry,
     * FORCE terminates playback.
     */
    public static MpvError playlistNext(Mpv mpv, PlaylistNextFlag flag) {
        return flag == null ? command(mpv, "playlist-next") : command(mpv, "playlist-next", flag.code);
    }

    public static MpvError playlistNext(Mpv mpv) {
        return command(mpv, "playlist-next");
    }

    /**
     * Goes to the previous playlist entry. WEAK (default) does nothing at the first entry.
     */
    public static MpvError playlistPrev(Mpv mpv, PlaylistNextFlag flag) {
        return flag == null ? command(mpv, "playlist-prev") : command(mpv, "playlist-prev", flag.code);
    }

    public static MpvError playlistPrev(Mpv mpv) {
        return command(mpv, "playlist-prev");
    }

    /**
     * Jumps to the next entry whose playlist-path differs (used for disc playlists).
     */
    public static MpvError playlistNextPlaylist(Mpv mpv) {
        return command(mpv, "playlist-next-playlist");
    }

    public static MpvError playlistPrevPlaylist(Mpv mpv) {
        return command(mpv, "playlist-prev-playlist");
    }

    /**
     * Plays the entry at the given index; CURRENT replays the current entry,
     * NONE stops playback while keeping the playlist.
     */
    public static MpvError playlistPlayIndex(Mpv mpv, int index) {
        return command(mpv, "playlist-play-index", Integer.toString(index));
    }

    public static MpvError playlistPlayIndex(Mpv mpv, PlayIndexSpecial special) {
        return command(mpv, "playlist-play-index", special.code);
    }

    /**
     * Loads a file/URL. REPLACE plays it immediately; APPEND adds it to the playlist;
     * APPEND_PLAY plays it if the player is idle; INSERT_NEXT/INSERT_NEXT_PLAY insert
     * after the current entry. An optional index sets the insert position for insert-*,
     * and an options string ("opt=val,...") applies per-file options.
     */
    public static MpvError loadfile(Mpv mpv, String url, LoadfileMode mode) {
        return loadfile(mpv, url, mode, -1, null);
    }

    public static MpvError loadfile(Mpv mpv, String url, LoadfileMode mode, int index) {
        return loadfile(mpv, url, mode, index, null);
    }

    public static MpvError loadfile(Mpv mpv, String url, LoadfileMode mode, int index, String options) {
        if (mode == LoadfileMode.REPLACE && index < 0 && options == null) return command(mpv, "loadfile", url);
        List<String> args = new java.util.ArrayList<>(5);
        args.add("loadfile");
        args.add(url);
        args.add(mode.code);
        if (index >= 0 || options != null) args.add(Integer.toString(Math.max(index, 0)));
        if (options != null) args.add(options);
        return command(mpv, args.toArray(String[]::new));
    }

    /**
     * Loads a playlist file (m3u/m3u8/...): REPLACE replaces the playlist,
     * APPEND adds its entries, INSERT_AT inserts at the given index.
     */
    public static MpvError loadlist(Mpv mpv, String url, LoadlistMode mode, int index) {
        if (mode == LoadlistMode.REPLACE && index < 0) return command(mpv, "loadlist", url);
        return index < 0
                ? command(mpv, "loadlist", url, mode.code)
                : command(mpv, "loadlist", url, mode.code, Integer.toString(index));
    }

    public static MpvError loadlist(Mpv mpv, String url, LoadlistMode mode) {
        return loadlist(mpv, url, mode, -1);
    }

    public static MpvError loadlist(Mpv mpv, String url) {
        return command(mpv, "loadlist", url);
    }

    /**
     * Empties the playlist, except for the currently played entry.
     */
    public static MpvError playlistClear(Mpv mpv) {
        return command(mpv, "playlist-clear");
    }

    /**
     * Removes the playlist entry at the index (current entry is allowed).
     */
    public static MpvError playlistRemove(Mpv mpv, int index) {
        return command(mpv, "playlist-remove", Integer.toString(index));
    }

    /**
     * Moves the entry at index1 to index2 ("playlists" the entry into that position).
     */
    public static MpvError playlistMove(Mpv mpv, int index1, int index2) {
        return command(mpv, "playlist-move", Integer.toString(index1), Integer.toString(index2));
    }

    /**
     * Shuffles the playlist (keeping the current entry first).
     */
    public static MpvError playlistShuffle(Mpv mpv) {
        return command(mpv, "playlist-shuffle");
    }

    /**
     * Undoes playlist-shuffle.
     */
    public static MpvError playlistUnshuffle(Mpv mpv) {
        return command(mpv, "playlist-unshuffle");
    }

    // ----- tracks -----

    /**
     * Adds an external subtitle file. SELECT selects it right away, AUTO only adds it,
     * CACHED keeps it available across file changes.
     */
    public static MpvError subAdd(Mpv mpv, String url, TrackAddMode mode, String title, String lang) {
        return addTrack(mpv, "sub-add", url, mode, title, lang);
    }

    /**
     * Steps forward (positive) or backward (negative) in the current subtitle line's
     * display timing. Optional flags: "primary"/"secondary" plus seek flags.
     */
    public static MpvError subStep(Mpv mpv, int skip, String... flags) {
        String[] args = new String[flags.length + 2];
        args[0] = "sub-step";
        args[1] = Integer.toString(skip);
        System.arraycopy(flags, 0, args, 2, flags.length);
        return command(mpv, args);
    }

    /**
     * Adds an external audio file; same flags as sub-add.
     */
    public static MpvError audioAdd(Mpv mpv, String url, TrackAddMode mode, String title, String lang) {
        return addTrack(mpv, "audio-add", url, mode, title, lang);
    }

    /**
     * Adds an external video file (e.g. cover art); same flags as sub-add plus albumart.
     */
    public static MpvError videoAdd(Mpv mpv, String url, TrackAddMode mode, String title, String lang, boolean albumart) {
        if (!albumart) return addTrack(mpv, "video-add", url, mode, title, lang);
        List<String> args = trackArgs("video-add", url, mode, title, lang);
        args.add("yes");
        return command(mpv, args.toArray(String[]::new));
    }

    /**
     * Removes the current (no id) or the given external subtitle track.
     * Built-in tracks cannot be removed.
     */
    public static MpvError subRemove(Mpv mpv) {
        return command(mpv, "sub-remove");
    }

    public static MpvError subRemove(Mpv mpv, int id) {
        return command(mpv, "sub-remove", Integer.toString(id));
    }

    /**
     * Reloads the current (no id) or the given subtitle track from disk.
     */
    public static MpvError subReload(Mpv mpv) {
        return command(mpv, "sub-reload");
    }

    public static MpvError subReload(Mpv mpv, int id) {
        return command(mpv, "sub-reload", Integer.toString(id));
    }

    public static MpvError audioRemove(Mpv mpv) {
        return command(mpv, "audio-remove");
    }

    public static MpvError audioRemove(Mpv mpv, int id) {
        return command(mpv, "audio-remove", Integer.toString(id));
    }

    public static MpvError audioReload(Mpv mpv) {
        return command(mpv, "audio-reload");
    }

    public static MpvError audioReload(Mpv mpv, int id) {
        return command(mpv, "audio-reload", Integer.toString(id));
    }

    public static MpvError videoRemove(Mpv mpv) {
        return command(mpv, "video-remove");
    }

    public static MpvError videoRemove(Mpv mpv, int id) {
        return command(mpv, "video-remove", Integer.toString(id));
    }

    public static MpvError videoReload(Mpv mpv) {
        return command(mpv, "video-reload");
    }

    public static MpvError videoReload(Mpv mpv, int id) {
        return command(mpv, "video-reload", Integer.toString(id));
    }

    /**
     * Adds an external subtitle file and selects it when select=true (sub-add select/auto).
     */
    public static MpvError addSubtitleFile(Mpv mpv, String path, boolean select) {
        return subAdd(mpv, path, select ? TrackAddMode.SELECT : TrackAddMode.AUTO, null, null);
    }

    /**
     * Adds an external audio file without selecting it (audio-add auto).
     */
    public static MpvError addAudioFile(Mpv mpv, String path) {
        return audioAdd(mpv, path, TrackAddMode.AUTO, null, null);
    }

    // ----- text, osd, overlays -----

    /**
     * Prints the (property-expanded) text to the terminal.
     */
    public static MpvError printText(Mpv mpv, String text) {
        return command(mpv, "print-text", text);
    }

    /**
     * Expands mpv property syntax (${property}) in the text and prints the result.
     */
    public static MpvError expandText(Mpv mpv, String text) {
        return command(mpv, "expand-text", text);
    }

    /**
     * Expands filesystem paths (~~/, ~/) and prints the result.
     */
    public static MpvError expandPath(Mpv mpv, String path) {
        return command(mpv, "expand-path", path);
    }

    /**
     * Normalizes and prints the filename (absolute path, no protocol prefixes).
     */
    public static MpvError normalizePath(Mpv mpv, String filename) {
        return command(mpv, "normalize-path", filename);
    }

    /**
     * Escapes a text for direct inclusion into an ASS event and prints the result.
     */
    public static MpvError escapeAss(Mpv mpv, String text) {
        return command(mpv, "escape-ass", text);
    }

    /**
     * Shows a text on the OSD for durationMs (default: -1, the --osd-duration value).
     * Level controls visibility per --osd-level rules (e.g. 0 forces display).
     */
    public static MpvError showText(Mpv mpv, String text, int durationMs, int level) {
        return command(mpv, "show-text", text, Integer.toString(durationMs), Integer.toString(level));
    }

    public static MpvError showText(Mpv mpv, String text) {
        return command(mpv, "show-text", text);
    }

    /**
     * Shows the playback progress on the OSD (like the "o" key).
     */
    public static MpvError showProgress(Mpv mpv) {
        return command(mpv, "show-progress");
    }

    /**
     * Adds a BGRA bitmap overlay from a file: (w*h*4) bytes starting at offset,
     * displayed at (x,y), scaled to dw x dh. Requires a video output.
     */
    public static MpvError overlayAdd(Mpv mpv, int id, int x, int y, String file, int offset,
                                      String fmt, int w, int h, int stride, int dw, int dh) {
        return command(mpv, "overlay-add", Integer.toString(id), Integer.toString(x), Integer.toString(y),
                file, Integer.toString(offset), fmt, Integer.toString(w), Integer.toString(h),
                Integer.toString(stride), Integer.toString(dw), Integer.toString(dh));
    }

    /**
     * Removes the overlay with the given id (no-op if it does not exist).
     */
    public static MpvError overlayRemove(Mpv mpv, int id) {
        return command(mpv, "overlay-remove", Integer.toString(id));
    }

    /**
     * Adds/updates/removes a text OSD overlay; named node command per the manual.
     * format: "ass-events" (data is ASS text) or "none" (removes the overlay);
     * z orders overlays; hidden=true adds it invisibly.
     */
    public static MpvError osdOverlay(Mpv mpv, int id, String format, String data, int z, boolean hidden) {
        try (Arena arena = Arena.ofConfined()) {
            long elem = LibMpv.MPV_NODE_LAYOUT.byteSize();
            MemorySegment values = arena.allocate(LibMpv.MPV_NODE_LAYOUT, 6L);
            values.set(ValueLayout.JAVA_LONG, 0, id);
            values.set(ValueLayout.JAVA_INT, 8, LibMpv.MPV_FORMAT_INT64);
            values.set(ValueLayout.ADDRESS, elem, arena.allocateFrom(format));
            values.set(ValueLayout.JAVA_INT, elem + 8, LibMpv.MPV_FORMAT_STRING);
            values.set(ValueLayout.ADDRESS, 2 * elem, arena.allocateFrom(data));
            values.set(ValueLayout.JAVA_INT, 2 * elem + 8, LibMpv.MPV_FORMAT_STRING);
            values.set(ValueLayout.JAVA_LONG, 3 * elem, z);
            values.set(ValueLayout.JAVA_INT, 3 * elem + 8, LibMpv.MPV_FORMAT_INT64);
            values.set(ValueLayout.JAVA_INT, 4 * elem, hidden ? 1 : 0);
            values.set(ValueLayout.JAVA_INT, 4 * elem + 8, LibMpv.MPV_FORMAT_FLAG);
            values.set(ValueLayout.JAVA_INT, 5 * elem, 0);
            values.set(ValueLayout.JAVA_INT, 5 * elem + 8, LibMpv.MPV_FORMAT_FLAG);

            MemorySegment list = arena.allocate(LibMpv.MPV_NODE_LIST_LAYOUT);
            list.set(ValueLayout.JAVA_INT, 0, 6);
            list.set(ValueLayout.ADDRESS, 8, values);
            list.set(ValueLayout.ADDRESS, 16, keys(arena, "id", "format", "data", "z", "hidden", "compute_bounds"));

            MemorySegment map = arena.allocate(LibMpv.MPV_NODE_LAYOUT);
            map.set(ValueLayout.ADDRESS, 0, list);
            map.set(ValueLayout.JAVA_INT, 8, LibMpv.MPV_FORMAT_NODE_MAP);

            MemorySegment result = arena.allocate(LibMpv.MPV_NODE_LAYOUT);
            MpvError err = MpvError.of(LibMpv.mpv_command_node(mpv.raw(), map, result));
            if (err == MpvError.SUCCESS) LibMpv.mpv_free_node_contents(result);
            return err;
        }
    }

    // ----- input -----

    /**
     * Dispatches a mouse event at the given coordinates (optional button + mode,
     * mode: single/double/down/up at position).
     */
    public static MpvError mouse(Mpv mpv, int x, int y, int button, String mode) {
        return command(mpv, "mouse", Integer.toString(x), Integer.toString(y),
                Integer.toString(button), mode);
    }

    public static MpvError mouse(Mpv mpv, int x, int y) {
        return command(mpv, "mouse", Integer.toString(x), Integer.toString(y));
    }

    /**
     * Sends a key press event; the bound command runs with the given scale factor
     * (for scalable commands like seek).
     */
    public static MpvError keypress(Mpv mpv, String name, double scale) {
        return command(mpv, "keypress", name, Double.toString(scale));
    }

    public static MpvError keypress(Mpv mpv, String name) {
        return command(mpv, "keypress", name);
    }

    public static MpvError keydown(Mpv mpv, String name) {
        return command(mpv, "keydown", name);
    }

    /**
     * Releases a key pressed with keydown. IMPORTANT: this libmpv build crashes
     * if the command is issued without any argument, so an empty name ("release all")
     * is sent as an empty string.
     */
    public static MpvError keyup(Mpv mpv, String name) {
        return command(mpv, "keyup", name == null ? "" : name);
    }

    public static MpvError keyup(Mpv mpv) {
        return command(mpv, "keyup", "");
    }

    /**
     * Binds a key to a full input command (input.conf naming scheme).
     */
    public static MpvError keybind(Mpv mpv, String name, String cmd, String comment) {
        return comment == null ? command(mpv, "keybind", name, cmd) : command(mpv, "keybind", name, cmd, comment);
    }

    public static MpvError keybind(Mpv mpv, String name, String cmd) {
        return command(mpv, "keybind", name, cmd);
    }

    /**
     * Enables a named input section. Note: the manual allows flags
     * ("select"/"exclusive"/"silent"), but this libmpv build rejects them.
     */
    public static MpvError enableSection(Mpv mpv, String name) {
        return command(mpv, "enable-section", name);
    }

    /**
     * Manual-defined flags variant; rejected by this libmpv build (INVALID_PARAMETER).
     */
    public static MpvError enableSection(Mpv mpv, String name, String flags) {
        return command(mpv, "enable-section", name, flags);
    }

    /**
     * Disables a named input section.
     */
    public static MpvError disableSection(Mpv mpv, String name) {
        return command(mpv, "disable-section", name);
    }

    /**
     * Defines (or redefines) an input section with input.conf-style contents.
     * Note: the manual allows a flags argument, but this libmpv build rejects it.
     */
    public static MpvError defineSection(Mpv mpv, String name, String contents) {
        return command(mpv, "define-section", name, contents);
    }

    /**
     * Manual-defined flags variant; rejected by this libmpv build (INVALID_PARAMETER).
     */
    public static MpvError defineSection(Mpv mpv, String name, String contents, String flags) {
        return command(mpv, "define-section", name, contents, flags);
    }

    /**
     * Replaces the input configuration with the given input.conf file.
     */
    public static MpvError loadInputConf(Mpv mpv, String filename) {
        return command(mpv, "load-input-conf", filename);
    }

    // ----- scripting / subprocess -----

    /**
     * Runs a subprocess with full control. If capture flags are set, returns
     * exit status, output and whether mpv killed the process; otherwise only
     * dispatches it (result fields are meaningless).
     */
    public static SubprocessResult subprocess(Mpv mpv, List<String> args,
                                              boolean captureStdout, boolean captureStderr) {
        try (Arena arena = Arena.ofConfined()) {
            long elem = LibMpv.MPV_NODE_LAYOUT.byteSize();
            MemorySegment values = arena.allocate(LibMpv.MPV_NODE_LAYOUT, 4L);

            MemorySegment argsValues = arena.allocate(LibMpv.MPV_NODE_LAYOUT, Math.max(args.size(), 1L));
            for (int i = 0; i < args.size(); i++) {
                long off = (long) i * elem;
                argsValues.set(ValueLayout.ADDRESS, off, arena.allocateFrom(args.get(i)));
                argsValues.set(ValueLayout.JAVA_INT, off + 8, LibMpv.MPV_FORMAT_STRING);
            }
            MemorySegment argsList = arena.allocate(LibMpv.MPV_NODE_LIST_LAYOUT);
            argsList.set(ValueLayout.JAVA_INT, 0, args.size());
            argsList.set(ValueLayout.ADDRESS, 8, argsValues);
            argsList.set(ValueLayout.ADDRESS, 16, MemorySegment.NULL);
            values.set(ValueLayout.ADDRESS, 0, argsList);
            values.set(ValueLayout.JAVA_INT, 8, LibMpv.MPV_FORMAT_NODE_ARRAY);
            values.set(ValueLayout.JAVA_INT, elem + 8, LibMpv.MPV_FORMAT_FLAG);
            values.set(ValueLayout.JAVA_INT, elem, captureStdout ? 1 : 0);
            values.set(ValueLayout.JAVA_INT, 2 * elem + 8, LibMpv.MPV_FORMAT_FLAG);
            values.set(ValueLayout.JAVA_INT, 2 * elem, captureStderr ? 1 : 0);
            values.set(ValueLayout.JAVA_INT, 3 * elem + 8, LibMpv.MPV_FORMAT_FLAG);
            values.set(ValueLayout.JAVA_INT, 3 * elem, 0);

            MemorySegment list = arena.allocate(LibMpv.MPV_NODE_LIST_LAYOUT);
            list.set(ValueLayout.JAVA_INT, 0, 4);
            list.set(ValueLayout.ADDRESS, 8, values);
            list.set(ValueLayout.ADDRESS, 16, keys(arena, "args", "capture_stdout", "capture_stderr", "detach"));

            MemorySegment map = arena.allocate(LibMpv.MPV_NODE_LAYOUT);
            map.set(ValueLayout.ADDRESS, 0, list);
            map.set(ValueLayout.JAVA_INT, 8, LibMpv.MPV_FORMAT_NODE_MAP);

            MemorySegment result = arena.allocate(LibMpv.MPV_NODE_LAYOUT);
            MpvError err = MpvError.of(LibMpv.mpv_command_node(mpv.raw(), map, result));
            if (err != MpvError.SUCCESS) return null;
            try {
                MpvNode node = new MpvNode(result);
                MpvNode statusNode = node.get("status");
                Long status = statusNode == null ? null : statusNode.asInt64();
                MpvNode killed = node.get("killed_by_us");
                String stdout = readCaptured(node, "stdout");
                String stderr = readCaptured(node, "stderr");
                return new SubprocessResult(status == null ? -1 : status.intValue(),
                        killed != null && killed.asFlag(), stdout, stderr);
            } finally {
                LibMpv.mpv_free_node_contents(result);
            }
        }
    }

    /**
     * Sends a message to all clients (scripts); args are passed as strings.
     */
    public static MpvError scriptMessage(Mpv mpv, String... args) {
        String[] all = new String[args.length + 1];
        all[0] = "script-message";
        System.arraycopy(args, 0, all, 1, args.length);
        return command(mpv, all);
    }

    /**
     * Sends a message to the client with the given name only.
     */
    public static MpvError scriptMessageTo(Mpv mpv, String target, String... args) {
        String[] all = new String[args.length + 2];
        all[0] = "script-message-to";
        all[1] = target;
        System.arraycopy(args, 0, all, 2, args.length);
        return command(mpv, all);
    }

    /**
     * Invokes a script-provided key binding; the name is "script-name/binding-name".
     */
    public static MpvError scriptBinding(Mpv mpv, String name) {
        return command(mpv, "script-binding", name);
    }

    /**
     * Loads a Lua/JS script file into the player.
     */
    public static MpvError loadScript(Mpv mpv, String filename) {
        return command(mpv, "load-script", filename);
    }

    // ----- screenshots -----

    /**
     * Takes a screenshot; SUBTITLES includes subs (default), VIDEO excludes them,
     * WINDOW captures the scaled output. Requires a video output and a frame.
     */
    public static MpvError screenshot(Mpv mpv, ScreenshotFlag flag) {
        return flag == null ? command(mpv, "screenshot") : command(mpv, "screenshot", flag.code);
    }

    public static MpvError screenshot(Mpv mpv) {
        return command(mpv, "screenshot");
    }

    /**
     * Takes a screenshot and writes it to the file (format from the extension).
     */
    public static MpvError screenshotToFile(Mpv mpv, String filename, ScreenshotFlag flag) {
        return flag == null
                ? command(mpv, "screenshot-to-file", filename)
                : command(mpv, "screenshot-to-file", filename, flag.code);
    }

    public static MpvError screenshotToFile(Mpv mpv, String filename) {
        return command(mpv, "screenshot-to-file", filename);
    }

    /**
     * Takes a screenshot into memory. Returns the raw BGRA/RGBA frame
     * (format depends on the format argument, e.g. "bgr0", "rgba", "rgba64"),
     * or null if no video output/frame is available.
     */
    public static Screenshot screenshotRaw(Mpv mpv, ScreenshotFlag flag, String format) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment result = arena.allocate(LibMpv.MPV_NODE_LAYOUT);
            MemorySegment args = stringNodeArgs(arena, "screenshot-raw",
                    flag == null ? null : flag.code, format);
            MpvError err = MpvError.of(LibMpv.mpv_command_node(mpv.raw(), args, result));
            if (err != MpvError.SUCCESS) return null;
            try {
                MpvNode node = new MpvNode(result);
                MpvNode data = node.get("data");
                MpvNode w = node.get("w");
                MpvNode h = node.get("h");
                MpvNode stride = node.get("stride");
                MpvNode fmt = node.get("format");
                if (data == null || w == null || h == null) return null;
                return new Screenshot(data.asByteArray(), (int) w.asInt64(), (int) h.asInt64(),
                        stride == null ? 0 : (int) stride.asInt64(),
                        fmt == null ? format : fmt.asString());
            } finally {
                LibMpv.mpv_free_node_contents(result);
            }
        }
    }

    // ----- filters -----

    /**
     * Changes the audio filter chain: SET replaces it, ADD/APPEND appends,
     * REMOVE deletes, TOGGLE toggles, CLR clears.
     */
    public static MpvError af(Mpv mpv, FilterOp op, String value) {
        return command(mpv, "af", op.code, value);
    }

    /**
     * Changes the video filter chain; same operations as af.
     */
    public static MpvError vf(Mpv mpv, FilterOp op, String value) {
        return command(mpv, "vf", op.code, value);
    }

    /**
     * Sends a command to the video filter with the given label.
     */
    public static MpvError vfCommand(Mpv mpv, String label, String command, String argument, String target) {
        return target == null
                ? command(mpv, "vf-command", label, command, argument)
                : command(mpv, "vf-command", label, command, argument, target);
    }

    public static MpvError vfCommand(Mpv mpv, String label, String command, String argument) {
        return command(mpv, "vf-command", label, command, argument);
    }

    /**
     * Sends a command to the audio filter with the given label.
     */
    public static MpvError afCommand(Mpv mpv, String label, String command, String argument, String target) {
        return target == null
                ? command(mpv, "af-command", label, command, argument)
                : command(mpv, "af-command", label, command, argument, target);
    }

    public static MpvError afCommand(Mpv mpv, String label, String command, String argument) {
        return command(mpv, "af-command", label, command, argument);
    }

    /**
     * Adds an external track of any type (sub-add/audio-add/video-add under the hood).
     */
    public static MpvError addExternalTrack(Mpv mpv, TrackType type, Path file, boolean select) {
        return addExternalTrack(mpv, type, file, select, null, null);
    }

    /**
     * Adds an external track of any type with optional title and language metadata.
     */
    public static MpvError addExternalTrack(Mpv mpv, TrackType type, Path file, boolean select,
                                            String title, String lang) {
        if (lang != null && title == null) title = "";
        return switch (type) {
            case AUDIO -> audioAdd(mpv, file.toString(), select ? TrackAddMode.SELECT : TrackAddMode.AUTO, title, lang);
            case VIDEO -> videoAdd(mpv, file.toString(), select ? TrackAddMode.SELECT : TrackAddMode.AUTO, title, lang, false);
            case SUB -> subAdd(mpv, file.toString(), select ? TrackAddMode.SELECT : TrackAddMode.AUTO, title, lang);
        };
    }

    /**
     * Removes an external track (audio-remove/sub-remove/video-remove by id).
     * Built-in tracks cannot be removed.
     */
    public static MpvError removeTrack(Mpv mpv, TrackInfo track) {
        return command(mpv, trackCommand(track.type(), "remove"), Integer.toString(track.id()));
    }

    /**
     * Reloads a track from disk (audio-reload/sub-reload/video-reload by id).
     */
    public static MpvError reloadTrack(Mpv mpv, TrackInfo track) {
        return command(mpv, trackCommand(track.type(), "reload"), Integer.toString(track.id()));
    }

    private static String trackCommand(TrackType type, String action) {
        return switch (type) {
            case AUDIO -> "audio-" + action;
            case VIDEO -> "video-" + action;
            case SUB -> "sub-" + action;
        };
    }

    // ----- shader commands -----

    /**
     * Appends a user GLSL shader to the glsl-shaders list. The file must exist.
     * Applied by GPU video outputs only.
     */
    public static MpvError addShader(Mpv mpv, String path) {
        return changeList(mpv, "glsl-shaders", "append", path);
    }

    /**
     * Removes all user GLSL shaders.
     */
    public static MpvError clearShaders(Mpv mpv) {
        return changeList(mpv, "glsl-shaders", "clr", "");
    }

    // ----- misc -----

    /**
     * Does nothing. Useful to eat keys in input sections.
     */
    public static MpvError ignore(Mpv mpv) {
        return command(mpv, "ignore");
    }

    /**
     * Drops all buffered audio/video data; breaks playback of normal files,
     * intended for low-latency live sources.
     */
    public static MpvError dropBuffers(Mpv mpv) {
        return command(mpv, "drop-buffers");
    }

    /**
     * Dumps the cached playback range [start, end] ("none"/"inf" allowed) to a mkv file.
     * Returns an error if the cache is disabled or the range is not cached.
     */
    public static MpvError dumpCache(Mpv mpv, String start, String end, String filename) {
        return command(mpv, "dump-cache", start, end, filename);
    }

    /**
     * Cycles the A-B loop state: none -> A set -> A+B set -> none.
     */
    public static MpvError abLoop(Mpv mpv) {
        return command(mpv, "ab-loop");
    }

    /**
     * Dumps the cached data between the A and B loop points to a mkv file.
     */
    public static MpvError abLoopDumpCache(Mpv mpv, String filename) {
        return command(mpv, "ab-loop-dump-cache", filename);
    }

    /**
     * Re-aligns the A/B loop points to keyframes within the cache (no arguments).
     */
    public static MpvError abLoopAlignCache(Mpv mpv) {
        return command(mpv, "ab-loop-align-cache");
    }

    /**
     * Lets the user drag the video window with the mouse; normally invoked
     * from a mouse binding.
     */
    public static MpvError beginVoDragging(Mpv mpv) {
        return command(mpv, "begin-vo-dragging");
    }

    /**
     * Shows the context menu from the menu-data property (requires OSC/console support).
     */
    public static MpvError contextMenu(Mpv mpv) {
        return command(mpv, "context-menu");
    }

    // ----- config -----

    /**
     * Applies a config profile at runtime; mode "restore" restores backed up
     * options if the profile defines profile-restore.
     */
    public static MpvError applyProfile(Mpv mpv, String name, String mode) {
        return mode == null ? command(mpv, "apply-profile", name) : command(mpv, "apply-profile", name, mode);
    }

    public static MpvError applyProfile(Mpv mpv, String name) {
        return command(mpv, "apply-profile", name);
    }

    /**
     * Loads an mpv config file, applying every option in its default section.
     */
    public static MpvError loadConfigFile(Mpv mpv, String filename) {
        return command(mpv, "load-config-file", filename);
    }

    // ----- plumbing -----

    /**
     * Runs any command verbatim; escape hatch for commands without a dedicated wrapper.
     * The first element is the command name.
     */
    public static MpvError command(Mpv mpv, String... args) {
        return MpvError.of(LibMpv.mpv_command(mpv.raw(), args));
    }

    /**
     * Runs a command given as a single input.conf-style string
     * ("seek 10 absolute" etc.). Arguments with spaces need quoting.
     */
    public static MpvError commandString(Mpv mpv, String command) {
        return MpvError.of(LibMpv.mpv_command_string(mpv.raw(), command));
    }

    /**
     * Queues a command asynchronously; the result arrives as
     * MPV_EVENT_COMMAND_REPLY with the same reply_userdata.
     */
    public static MpvError commandAsync(Mpv mpv, long replyUserdata, String... args) {
        return MpvError.of(LibMpv.mpv_command_async(mpv.raw(), replyUserdata, args));
    }

    /**
     * Asks all queued async commands with the given reply_userdata to abort.
     */
    public static void abortAsyncCommand(Mpv mpv, long replyUserdata) {
        LibMpv.mpv_abort_async_command(mpv.raw(), replyUserdata);
    }

    /**
     * Blocks until all queued async commands of this client have been answered.
     */
    public static void waitAsyncRequests(Mpv mpv) {
        LibMpv.mpv_wait_async_requests(mpv.raw());
    }

    /**
     * Runs any command verbatim; escape hatch for commands without a dedicated wrapper.
     * The first element is the command name.
     */
    public static MpvError run(Mpv mpv, String... args) {
        return command(mpv, args);
    }

    /**
     * Runs an external program ("run" command); args are passed unescaped.
     * Does not wait for the process or capture its output: use subprocess() for that.
     */
    public static MpvError runProgram(Mpv mpv, String program, String... args) {
        String[] all = new String[args.length + 2];
        all[0] = "run";
        all[1] = program;
        System.arraycopy(args, 0, all, 2, args.length);
        return command(mpv, all);
    }

    private static List<String> trackArgs(String cmd, String url, TrackAddMode mode, String title, String lang) {
        List<String> args = new java.util.ArrayList<>(5);
        args.add(cmd);
        args.add(url);
        args.add(mode == null ? TrackAddMode.SELECT.code : mode.code);
        if (title != null) args.add(title);
        if (lang != null) args.add(lang);
        return args;
    }

    private static MpvError addTrack(Mpv mpv, String cmd, String url, TrackAddMode mode, String title, String lang) {
        return command(mpv, trackArgs(cmd, url, mode, title, lang).toArray(String[]::new));
    }

    /**
     * Builds an mpv_node of format NODE_ARRAY holding the given strings,
     * for use with mpv_command_node.
     */
    private static MemorySegment stringNodeArgs(Arena arena, String... args) {
        MemorySegment values = arena.allocate(LibMpv.MPV_NODE_LAYOUT, Math.max(args.length, 1L));
        for (int i = 0; i < args.length; i++) {
            long off = (long) i * LibMpv.MPV_NODE_LAYOUT.byteSize();
            values.set(ValueLayout.ADDRESS, off, arena.allocateFrom(args[i]));
            values.set(ValueLayout.JAVA_INT, off + 8, LibMpv.MPV_FORMAT_STRING);
        }
        MemorySegment list = arena.allocate(LibMpv.MPV_NODE_LIST_LAYOUT);
        list.set(ValueLayout.JAVA_INT, 0, args.length);
        list.set(ValueLayout.ADDRESS, 8, values);
        list.set(ValueLayout.ADDRESS, 16, MemorySegment.NULL);
        MemorySegment node = arena.allocate(LibMpv.MPV_NODE_LAYOUT);
        node.set(ValueLayout.ADDRESS, 0, list);
        node.set(ValueLayout.JAVA_INT, 8, LibMpv.MPV_FORMAT_NODE_ARRAY);
        return node;
    }

    private static MemorySegment keys(Arena arena, String... names) {
        MemorySegment keys = arena.allocate(ValueLayout.ADDRESS, names.length);
        for (int i = 0; i < names.length; i++) {
            keys.setAtIndex(ValueLayout.ADDRESS, i, arena.allocateFrom(names[i]));
        }
        return keys;
    }

    private static String readCaptured(MpvNode result, String key) {
        MpvNode value = result.get(key);
        if (value == null) return "";
        return new String(value.asByteArray(), StandardCharsets.UTF_8);
    }

    private MpvCmds() {
    }
}
