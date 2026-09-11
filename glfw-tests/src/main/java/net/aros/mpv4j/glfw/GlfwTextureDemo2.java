package net.aros.mpv4j.glfw;

import net.aros.mpv4j.mpv.Mpv;
import net.aros.mpv4j.mpv.MpvError;
import net.aros.mpv4j.mpv.MpvRenderContext;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33.*;

public final class GlfwTextureDemo2 {
    private static final String VS_SRC = """
            #version 330 core
            layout (location = 0) in vec2 aPos;
            layout (location = 1) in vec2 aUV;
            out vec2 vUV;
            void main() {
                vUV = aUV;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }""";

    private static final String FS_SRC = """
            #version 330 core
            in vec2 vUV;
            out vec4 fragColor;
            uniform sampler2D uTex;
            void main() {
                fragColor = texture(uTex, vUV);
            }""";

    public static void main(String[] args) {
        int maxFrames = -1;
        boolean verify = false;
        String media = null;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--frames" -> maxFrames = Integer.parseInt(args[++i]);
                case "--verify" -> verify = true;
                default -> media = args[i];
            }
        }
        if (media == null) {
            System.err.println("media not specified");
            return;
        }
        Path mediaPath = Paths.get(media).toAbsolutePath();
        if (!Files.exists(mediaPath)) {
            System.err.println("media not found: " + media);
            return;
        }

        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit()) throw new IllegalStateException("glfwInit() failed");
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);

        long window = glfwCreateWindow(960, 540, "mpv4j glfw texture demo 2 (high-level api)", 0, 0);
        if (window == 0) throw new IllegalStateException("glfwCreateWindow() failed");
        glfwMakeContextCurrent(window);
        glfwSwapInterval(1);
        GL.createCapabilities();

        int[] w = new int[1];
        int[] h = new int[1];
        glfwGetFramebufferSize(window, w, h);
        int width = w[0];
        int height = h[0];

        int shaderProgram = linkProgram();
        int vao = buildQuad();
        int texture = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, texture);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0);

        int fbo = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, fbo);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture, 0);
        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("fbo incomplete");
        }
        glBindFramebuffer(GL_FRAMEBUFFER, 0);

        glfwSetKeyCallback(window, (win, key, scancode, action, mods) -> {
            if (key == GLFW_KEY_ESCAPE && action == GLFW_PRESS) glfwSetWindowShouldClose(win, true);
        });

        Mpv mpv = Mpv.create();
        mpv.setOptionString("vo", "libmpv");
        MpvError initError = mpv.initialize();
        if (initError != MpvError.SUCCESS) {
            throw new IllegalStateException("mpv_initialize(): " + initError);
        }

        MpvRenderContext renderContext = MpvRenderContext.createOpenGL(mpv, GLFW::glfwGetProcAddress);
        renderContext.setFlipY(true);

        MpvError loadError = mpv.command("loadfile", mediaPath.toString());
        if (loadError != MpvError.SUCCESS) {
            throw new IllegalStateException("loadfile: " + loadError);
        }

        try {
            glfwSetFramebufferSizeCallback(window, (win, fw, fh) -> {
                if (fw == 0 || fh == 0) return;
                glBindTexture(GL_TEXTURE_2D, texture);
                glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, fw, fh, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0);
            });

            int frames = 0;
            java.nio.ByteBuffer top = java.nio.ByteBuffer.allocateDirect(4);
            java.nio.ByteBuffer bottom = java.nio.ByteBuffer.allocateDirect(4);

            while (!glfwWindowShouldClose(window) && (maxFrames < 0 || frames < maxFrames)) {
                glfwPollEvents();

                glClearColor(0.1f, 0.1f, 0.1f, 1f);
                glClear(GL_COLOR_BUFFER_BIT);

                glBindFramebuffer(GL_FRAMEBUFFER, fbo);
                glViewport(0, 0, width, height);
                MpvError renderError = renderContext.renderToFbo(texture, width, height, GL_RGBA8);
                if (renderError != MpvError.SUCCESS) {
                    throw new IllegalStateException("renderToFbo(): " + renderError);
                }

                glBindFramebuffer(GL_FRAMEBUFFER, 0);
                glViewport(0, 0, width, height);
                glActiveTexture(GL_TEXTURE0);
                glBindTexture(GL_TEXTURE_2D, texture);
                glUseProgram(shaderProgram);
                glUniform1i(glGetUniformLocation(shaderProgram, "uTex"), 0);
                glBindVertexArray(vao);
                glDrawElements(GL_TRIANGLES, 6, GL_UNSIGNED_INT, 0);
                glBindVertexArray(0);

                glfwSwapBuffers(window);
                frames++;

                if (verify && frames == 45) {
                    Double timePos = mpv.getPropertyDouble("time-pos");
                    top.clear();
                    bottom.clear();
                    glReadPixels(width / 2, height - 8, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, top);
                    glReadPixels(width / 2, 8, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, bottom);
                    System.out.printf("verify: time-pos=%s top=(%d, %d, %d) bottom=(%d, %d, %d)%n",
                            timePos,
                            top.get(0) & 0xFF, top.get(1) & 0xFF, top.get(2) & 0xFF,
                            bottom.get(0) & 0xFF, bottom.get(1) & 0xFF, bottom.get(2) & 0xFF);
                }
            }
        } finally {
            renderContext.close();
            mpv.close();
            glfwFreeCallbacks(window);
            glfwDestroyWindow(window);
            glfwTerminate();
            glfwSetErrorCallback(null).free();
        }
        System.out.println("frames rendered: ok");
    }

    private static int linkProgram() {
        int program = glCreateProgram();
        int vs = glCreateShader(GL_VERTEX_SHADER);
        glShaderSource(vs, VS_SRC);
        glCompileShader(vs);
        if (glGetShaderi(vs, GL_COMPILE_STATUS) == GL_FALSE) {
            throw new IllegalStateException("vertex shader: " + glGetShaderInfoLog(vs));
        }
        int fs = glCreateShader(GL_FRAGMENT_SHADER);
        glShaderSource(fs, FS_SRC);
        glCompileShader(fs);
        if (glGetShaderi(fs, GL_COMPILE_STATUS) == GL_FALSE) {
            throw new IllegalStateException("fragment shader: " + glGetShaderInfoLog(fs));
        }
        glAttachShader(program, vs);
        glAttachShader(program, fs);
        glLinkProgram(program);
        if (glGetProgrami(program, GL_LINK_STATUS) == GL_FALSE) {
            throw new IllegalStateException("program link: " + glGetProgramInfoLog(program));
        }
        return program;
    }

    private static int buildQuad() {
        float[] quad = {
                -1f, -1f, 0f, 0f,
                1f, -1f, 1f, 0f,
                1f, 1f, 1f, 1f,
                -1f, 1f, 0f, 1f
        };
        int[] indices = {0, 1, 2, 0, 2, 3};

        int vao = glGenVertexArrays();
        int vbo = glGenBuffers();
        int ebo = glGenBuffers();
        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, quad, GL_STATIC_DRAW);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ebo);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, indices, GL_STATIC_DRAW);
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 16, 0);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(1, 2, GL_FLOAT, false, 16, 8);
        glEnableVertexAttribArray(1);
        glBindVertexArray(0);
        return vao;
    }
}
