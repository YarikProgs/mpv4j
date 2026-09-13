package net.aros.mpv4j.mpv;

import net.aros.mpv4j.TestMedia;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static net.aros.mpv4j.mpv.MpvError.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ShaderTest {

    @Test
    void shaderListRoundtrip() throws Exception {
        Path media = TestMedia.plainVideo();
        assumeTrue(media != null, "ffmpeg not available");

        Path first = Files.writeString(Files.createTempFile("mpv4j-shader1", ".glsl"),
                "//!HOOK MAIN\n//!BIND HOOKED\n//first\n");
        Path second = Files.writeString(Files.createTempFile("mpv4j-shader2", ".glsl"),
                "//!HOOK MAIN\n//!BIND HOOKED\n//second\n");

        Mpv mpv = Mpv.create();
        try {
            MpvOps.setOptionString(mpv, "vo", "null");
            MpvOps.setOptionString(mpv, "ao", "null");
            assertEquals(SUCCESS, mpv.initialize());

            assertTrue(MpvProps.getShaders(mpv).isEmpty());

            assertEquals(SUCCESS, MpvCmds.addShader(mpv, first.toString()));
            assertEquals(SUCCESS, MpvCmds.addShader(mpv, second.toString()));
            assertEquals(List.of(first.toString(), second.toString()), MpvProps.getShaders(mpv));

            assertEquals(SUCCESS, MpvCmds.clearShaders(mpv));
            assertTrue(MpvProps.getShaders(mpv).isEmpty());

            assertEquals(SUCCESS, MpvCmds.command(mpv, "loadfile", media.toString()));
            TestMedia.waitForFileLoaded(mpv);
        } finally {
            mpv.close();
        }
    }
}
