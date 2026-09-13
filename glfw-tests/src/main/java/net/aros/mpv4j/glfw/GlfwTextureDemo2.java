package net.aros.mpv4j.glfw;

import net.aros.mpv4j.mpv.Mpv;
import net.aros.mpv4j.mpv.MpvCmds;
import net.aros.mpv4j.mpv.MpvError;
import net.aros.mpv4j.mpv.MpvOps;
import net.aros.mpv4j.mpv.MpvProps;
import net.aros.mpv4j.mpv.MpvRenderContext;
import net.aros.mpv4j.mpv.TrackInfo;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;

public final class GlfwTextureDemo2 {
    public static void main(String[] args) {
        GlfwDemoShell.Config config = GlfwDemoShell.parseArgs(args);
        if (!Files.exists(config.media())) {
            System.err.println("media not found: " + config.media());
            return;
        }
        GlfwDemoShell.run("mpv4j glfw texture demo 2 (high-level api)", config, new LayerDemo(config));
    }

    private static final class LayerDemo implements GlfwDemoShell.Demo {
        private final GlfwDemoShell.Config config;
        private Mpv mpv;
        private MpvRenderContext renderContext;

        private LayerDemo(GlfwDemoShell.Config config) {
            this.config = config;
        }

        @Override
        public void onSceneReady() {
            mpv = Mpv.create();
            MpvOps.vo(mpv, "libmpv");
            MpvProps.subScale(mpv, 4);
            MpvProps.speed(mpv, 5);
            MpvProps.volume(mpv, 50);
            MpvOps.subAutoLoad(mpv, MpvOps.AutoLoadMode.FUZZY);
            MpvOps.audioAutoLoad(mpv, MpvOps.AutoLoadMode.FUZZY);
            MpvError initError = mpv.initialize();
            if (initError != MpvError.SUCCESS) {
                throw new IllegalStateException("mpv_initialize(): " + initError);
            }

            renderContext = MpvRenderContext.createOpenGL(mpv, GLFW::glfwGetProcAddress);
            renderContext.setFlipY(true);

            MpvError loadError = MpvCmds.loadfile(mpv, config.media().toAbsolutePath().toString(), MpvCmds.LoadfileMode.REPLACE);
            if (loadError != MpvError.SUCCESS) {
                throw new IllegalStateException("loadfile: " + loadError);
            }
        }

        @Override
        public void renderMpvFrame(int texture, int width, int height) {
            MpvError renderError = renderContext.renderToFbo(texture, width, height, org.lwjgl.opengl.GL33.GL_RGBA8);
            if (renderError != MpvError.SUCCESS) {
                throw new IllegalStateException("renderToFbo(): " + renderError);
            }
        }

        @Override
        public void onVerifyFrame() {
            System.out.println("time-pos=" + MpvProps.getPropertyDouble(mpv, "time-pos"));
            for (TrackInfo track : MpvProps.getTrackList(mpv)) {
                if (track.external()) {
                    System.out.println("external track: " + track.type() + " \"" + track.title()
                            + "\" lang=" + track.lang() + " file=" + track.externalFilename());
                }
            }
        }

        @Override
        public void close() {
            if (renderContext != null) renderContext.close();
            if (mpv != null) mpv.close();
        }
    }
}
