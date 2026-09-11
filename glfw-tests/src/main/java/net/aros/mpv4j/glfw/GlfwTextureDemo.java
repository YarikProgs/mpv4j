package net.aros.mpv4j.glfw;

import net.aros.mpv4j.raw.LibMpv;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33.*;

public final class GlfwTextureDemo {
    private static final Linker LINKER = Linker.nativeLinker();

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

    private static MemorySegment getProcAddress(MemorySegment ctx, MemorySegment name) {
        String fn = name.reinterpret(Long.MAX_VALUE).getString(0);
        long addr = glfwGetProcAddress(fn);
        return addr == 0L ? MemorySegment.NULL : MemorySegment.ofAddress(addr);
    }

    private static int compileShader(int type, String src) {
        int shader = glCreateShader(type);
        glShaderSource(shader, src);
        glCompileShader(shader);
        if (glGetShaderi(shader, GL_COMPILE_STATUS) == GL_FALSE) {
            throw new IllegalStateException("shader compile error: " + glGetShaderInfoLog(shader));
        }
        return shader;
    }

    public static void main(String[] args) throws Throwable {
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
        glfwWindowHint(GLFW_VISIBLE, GLFW_TRUE);

        long window = glfwCreateWindow(960, 540, "mpv4j glfw texture demo", 0, 0);
        if (window == 0) throw new IllegalStateException("glfwCreateWindow() failed");
        glfwMakeContextCurrent(window);
        glfwSwapInterval(1);
        GL.createCapabilities();

        int[] w = new int[1];
        int[] h = new int[1];
        glfwGetFramebufferSize(window, w, h);
        int width = w[0];
        int height = h[0];

        int shaderProgram = glCreateProgram();
        glAttachShader(shaderProgram, compileShader(GL_VERTEX_SHADER, VS_SRC));
        glAttachShader(shaderProgram, compileShader(GL_FRAGMENT_SHADER, FS_SRC));
        glLinkProgram(shaderProgram);
        if (glGetProgrami(shaderProgram, GL_LINK_STATUS) == GL_FALSE) {
            throw new IllegalStateException("program link error: " + glGetProgramInfoLog(shaderProgram));
        }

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

        MemorySegment mpv = LibMpv.mpv_create();
        LibMpv.mpv_set_option_string(mpv, "vo", "libmpv");
        int err = LibMpv.mpv_initialize(mpv);
        if (err != LibMpv.MPV_ERROR_SUCCESS) {
            throw new IllegalStateException("mpv_initialize(): " + LibMpv.mpv_error_string(err));
        }
        LibMpv.mpv_request_log_messages(mpv, "warn");

        MethodHandle getProc = MethodHandles.lookup()
                .findStatic(GlfwTextureDemo.class, "getProcAddress",
                        MethodType.methodType(MemorySegment.class, MemorySegment.class, MemorySegment.class));
        MemorySegment procStub = LINKER.upcallStub(getProc,
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
                Arena.global());

        Arena arena = Arena.global();
        try {
            MemorySegment initParams = arena.allocate(LibMpv.MPV_OPENGL_INIT_PARAMS_LAYOUT);
            initParams.set(ValueLayout.ADDRESS, 0, procStub);
            initParams.set(ValueLayout.ADDRESS, 8, MemorySegment.NULL);

            MemorySegment createParams = arena.allocate(LibMpv.MPV_RENDER_PARAM_LAYOUT, 3L);
            createParams.set(ValueLayout.JAVA_INT, 0, LibMpv.MPV_RENDER_PARAM_API_TYPE);
            createParams.set(ValueLayout.ADDRESS, 8, arena.allocateFrom("opengl"));
            createParams.set(ValueLayout.JAVA_INT, 16, LibMpv.MPV_RENDER_PARAM_OPENGL_INIT_PARAMS);
            createParams.set(ValueLayout.ADDRESS, 24, initParams);

            MemorySegment rcRes = arena.allocate(ValueLayout.ADDRESS);
            err = LibMpv.mpv_render_context_create(rcRes, mpv, createParams);
            if (err != LibMpv.MPV_ERROR_SUCCESS) {
                throw new IllegalStateException("mpv_render_context_create(): " + LibMpv.mpv_error_string(err));
            }
            MemorySegment rc = rcRes.get(ValueLayout.ADDRESS, 0);

            int loadErr = LibMpv.mpv_command(mpv, "loadfile", mediaPath.toString());
            if (loadErr != LibMpv.MPV_ERROR_SUCCESS) {
                throw new IllegalStateException("loadfile: " + LibMpv.mpv_error_string(loadErr));
            }

            MemorySegment fboParams = arena.allocate(LibMpv.MPV_RENDER_PARAM_LAYOUT, 3L);
            MemorySegment fboStruct = arena.allocate(LibMpv.MPV_OPENGL_FBO_LAYOUT);
            MemorySegment flipY = arena.allocateFrom(ValueLayout.JAVA_INT, 1);
            fboParams.set(ValueLayout.JAVA_INT, 0, LibMpv.MPV_RENDER_PARAM_OPENGL_FBO);
            fboParams.set(ValueLayout.ADDRESS, 8, fboStruct);
            fboParams.set(ValueLayout.JAVA_INT, 16, LibMpv.MPV_RENDER_PARAM_FLIP_Y);
            fboParams.set(ValueLayout.ADDRESS, 24, flipY);

            updateFboParams(fboStruct, texture, width, height);

            glfwSetFramebufferSizeCallback(window, (win, fw, fh) -> {
                if (fw == 0 || fh == 0) return;
                glBindTexture(GL_TEXTURE_2D, texture);
                glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, fw, fh, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0);
                updateFboParams(fboStruct, texture, fw, fh);
            });

            int frames = 0;
            ByteBuffer top = ByteBuffer.allocateDirect(4);
            ByteBuffer bottom = ByteBuffer.allocateDirect(4);

            while (!glfwWindowShouldClose(window) && (maxFrames < 0 || frames < maxFrames)) {
                glfwPollEvents();

                glClearColor(0.1f, 0.1f, 0.1f, 1f);
                glClear(GL_COLOR_BUFFER_BIT);

                glBindFramebuffer(GL_FRAMEBUFFER, fbo);
                glViewport(0, 0, width, height);
                err = LibMpv.mpv_render_context_render(rc, fboParams);
                if (err != LibMpv.MPV_ERROR_SUCCESS) {
                    throw new IllegalStateException("mpv_render_context_render(): " + LibMpv.mpv_error_string(err));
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
                    System.out.printf("mpv: time-pos=%s eof=%s vo-configured=%s path=%s%n",
                            str(LibMpv.mpv_get_property_string(mpv, "time-pos")),
                            str(LibMpv.mpv_get_property_string(mpv, "eof-reached")),
                            str(LibMpv.mpv_get_property_string(mpv, "vo-configured")),
                            str(LibMpv.mpv_get_property_string(mpv, "path")));

                    top.clear();
                    bottom.clear();
                    glReadPixels(width / 2, height - 8, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, top);
                    glReadPixels(width / 2, 8, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, bottom);
                    System.out.printf("verify: top=(%d, %d, %d) bottom=(%d, %d, %d)%n",
                            top.get(0) & 0xFF, top.get(1) & 0xFF, top.get(2) & 0xFF,
                            bottom.get(0) & 0xFF, bottom.get(1) & 0xFF, bottom.get(2) & 0xFF);
                }
            }

            LibMpv.mpv_render_context_free(rc);
        } finally {
            LibMpv.mpv_terminate_destroy(mpv);
            glfwFreeCallbacks(window);
            glfwDestroyWindow(window);
            glfwTerminate();
            glfwSetErrorCallback(null).free();
        }
        System.out.println("frames rendered: ok");
    }

    private static String str(MemorySegment seg) {
        return seg.address() == 0 ? "(null)" : seg.reinterpret(Long.MAX_VALUE).getString(0);
    }

    private static void updateFboParams(MemorySegment fboStruct, int texture, int width, int height) {
        fboStruct.set(ValueLayout.JAVA_INT, 0, texture);
        fboStruct.set(ValueLayout.JAVA_INT, 4, width);
        fboStruct.set(ValueLayout.JAVA_INT, 8, height);
        fboStruct.set(ValueLayout.JAVA_INT, 12, GL_RGBA8);
    }
}
