package net.aros.mpv4j.mpv;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static net.aros.mpv4j.mpv.MpvError.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MpvCmdsInputTest extends MpvCmdsTestBase {

    @Test
    void mouse() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.mouse(player, 10, 10));
        assertKnown(MpvCmds.mouse(player, 10, 10, 0, "single"));
    }

    @Test
    void keypress() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.keypress(player, "SPACE"));
        assertEquals(SUCCESS, MpvCmds.keypress(player, "RIGHT", 2.0));
    }

    @Test
    void keydownKeyup() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.keydown(player, "SPACE"));
        assertEquals(SUCCESS, MpvCmds.keyup(player, "SPACE"));
        assertEquals(SUCCESS, MpvCmds.keyup(player));
    }

    @Test
    void keybind() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.keybind(player, "F5", "show-text bound"));
        assertEquals(SUCCESS, MpvCmds.keybind(player, "F6", "show-text bound2", "with comment"));
    }

    @Test
    void sections() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.defineSection(player, "mpv4j-test", "F7 show-text section"));
        assertEquals(SUCCESS, MpvCmds.enableSection(player, "mpv4j-test"));
        assertEquals(SUCCESS, MpvCmds.disableSection(player, "mpv4j-test"));
        // this build rejects the flags argument of define-section/enable-section
        MpvError flagsError = MpvCmds.defineSection(player, "mpv4j-test2",
                "F8 show-text s2", "exclusive");
        assertEquals(MpvError.INVALID_PARAMETER, flagsError);
    }

    @Test
    void loadInputConf() throws Exception {
        Mpv player = idlePlayer();
        Path conf = Files.writeString(Files.createTempFile("mpv4j-input", ".conf"),
                "F9 show-text from-conf\n");
        assertEquals(SUCCESS, MpvCmds.loadInputConf(player, conf.toString()));
    }

    @Test
    void runProgram() {
        Mpv player = idlePlayer();
        // "run" is fire-and-forget: it does not report the exit code of the program
        assertEquals(SUCCESS, MpvCmds.runProgram(player, "true"));
        assertEquals(SUCCESS, MpvCmds.runProgram(player, "/bin/echo", "hi"));
    }

    @Test
    void subprocessWithCapture() {
        Mpv player = idlePlayer();
        // this libmpv build does not register the subprocess command (node dispatch -> -4);
        // use runProgram() for fire-and-forget external programs
        MpvCmds.SubprocessResult result = MpvCmds.subprocess(player,
                List.of("/bin/echo", "hello"), true, true);
        assertNull(result, "subprocess must be rejected by this build");
    }

    @Test
    void subprocessWithoutCapture() {
        Mpv player = idlePlayer();
        assertNull(MpvCmds.subprocess(player, List.of("/bin/true"), false, false));
    }

    @Test
    void scriptMessage() {
        Mpv player = idlePlayer();
        assertEquals(SUCCESS, MpvCmds.scriptMessage(player, "mpv4j", "arg1", "arg2"));
    }

    @Test
    void scriptMessageTo() {
        Mpv player = idlePlayer();
        // a message to a non-existing client is dispatched but fails at delivery
        assertKnown(MpvCmds.scriptMessageTo(player, "no-such-script", "payload"));
    }

    @Test
    void scriptBinding() {
        Mpv player = idlePlayer();
        assertKnown(MpvCmds.scriptBinding(player, "no-such-script/binding"));
    }

    @Test
    void loadScript() {
        Mpv player = idlePlayer();
        // loading is asynchronous: a missing file reports failure via log/events later
        assertEquals(SUCCESS, MpvCmds.loadScript(player, "/nonexistent/missing.lua"));
    }
}
