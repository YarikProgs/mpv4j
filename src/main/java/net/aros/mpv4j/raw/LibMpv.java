package net.aros.mpv4j.raw;

import net.aros.mpv4j.Mpv4j;

import java.io.IOException;
import java.io.InputStream;
import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

@SuppressWarnings("CodeBlock2Expr")
public final class LibMpv {
    private static final Linker LINKER = Linker.nativeLinker();
    private static final Arena ARENA = Arena.global();
    private static final SymbolLookup LOOKUP = SymbolLookup.libraryLookup(locateNativeLib(), ARENA);
    private static final SymbolLookup LIBC = LINKER.defaultLookup();


    public static int
            MPV_ERROR_SUCCESS = 0,
            MPV_ERROR_EVENT_QUEUE_FULL = -1,
            MPV_ERROR_NOMEM = -2,
            MPV_ERROR_UNINITIALIZED = -3,
            MPV_ERROR_INVALID_PARAMETER = -4,
            MPV_ERROR_OPTION_NOT_FOUND = -5,
            MPV_ERROR_OPTION_FORMAT = -6,
            MPV_ERROR_OPTION_ERROR = -7,
            MPV_ERROR_PROPERTY_NOT_FOUND = -8,
            MPV_ERROR_PROPERTY_FORMAT = -9,
            MPV_ERROR_PROPERTY_UNAVAILABLE = -10,
            MPV_ERROR_PROPERTY_ERROR = -11,
            MPV_ERROR_COMMAND = -12,
            MPV_ERROR_LOADING_FAILED = -13,
            MPV_ERROR_AO_INIT_FAILED = -14,
            MPV_ERROR_VO_INIT_FAILED = -15,
            MPV_ERROR_NOTHING_TO_PLAY = -16,
            MPV_ERROR_UNKNOWN_FORMAT = -17,
            MPV_ERROR_UNSUPPORTED = -18,
            MPV_ERROR_NOT_IMPLEMENTED = -19,
            MPV_ERROR_GENERIC = -20;

    public static int
            MPV_FORMAT_NONE = 0,
            MPV_FORMAT_STRING = 1,
            MPV_FORMAT_OSD_STRING = 2,
            MPV_FORMAT_FLAG = 3,
            MPV_FORMAT_INT64 = 4,
            MPV_FORMAT_DOUBLE = 5,
            MPV_FORMAT_NODE = 6,
            MPV_FORMAT_NODE_ARRAY = 7,
            MPV_FORMAT_NODE_MAP = 8,
            MPV_FORMAT_BYTE_ARRAY = 9;

    public static int
            MPV_EVENT_NONE = 0,
            MPV_EVENT_SHUTDOWN = 1,
            MPV_EVENT_LOG_MESSAGE = 2,
            MPV_EVENT_GET_PROPERTY_REPLY = 3,
            MPV_EVENT_SET_PROPERTY_REPLY = 4,
            MPV_EVENT_COMMAND_REPLY = 5,
            MPV_EVENT_START_FILE = 6,
            MPV_EVENT_END_FILE = 7,
            MPV_EVENT_FILE_LOADED = 8,
            MPV_EVENT_IDLE = 11,
            MPV_EVENT_TICK = 14,
            MPV_EVENT_CLIENT_MESSAGE = 16,
            MPV_EVENT_VIDEO_RECONFIG = 17,
            MPV_EVENT_AUDIO_RECONFIG = 18,
            MPV_EVENT_SEEK = 20,
            MPV_EVENT_PLAYBACK_RESTART = 21,
            MPV_EVENT_PROPERTY_CHANGE = 22,
            MPV_EVENT_QUEUE_OVERFLOW = 24,
            MPV_EVENT_HOOK = 25;

    public static int
            MPV_LOG_LEVEL_NONE = 0,
            MPV_LOG_LEVEL_FATAL = 10,
            MPV_LOG_LEVEL_ERROR = 20,
            MPV_LOG_LEVEL_WARN = 30,
            MPV_LOG_LEVEL_INFO = 40,
            MPV_LOG_LEVEL_V = 50,
            MPV_LOG_LEVEL_DEBUG = 60,
            MPV_LOG_LEVEL_TRACE = 70;

    public static int
            MPV_END_FILE_REASON_EOF = 0,
            MPV_END_FILE_REASON_STOP = 2,
            MPV_END_FILE_REASON_QUIT = 3,
            MPV_END_FILE_REASON_ERROR = 4,
            MPV_END_FILE_REASON_REDIRECT = 5;

    public static int
            MPV_RENDER_PARAM_INVALID = 0,
            MPV_RENDER_PARAM_API_TYPE = 1,
            MPV_RENDER_PARAM_OPENGL_INIT_PARAMS = 2,
            MPV_RENDER_PARAM_OPENGL_FBO = 3,
            MPV_RENDER_PARAM_FLIP_Y = 4,
            MPV_RENDER_PARAM_DEPTH = 5,
            MPV_RENDER_PARAM_ICC_PROFILE = 6,
            MPV_RENDER_PARAM_AMBIENT_LIGHT = 7,
            MPV_RENDER_PARAM_X11_DISPLAY = 8,
            MPV_RENDER_PARAM_WL_DISPLAY = 9,
            MPV_RENDER_PARAM_ADVANCED_CONTROL = 10,
            MPV_RENDER_PARAM_NEXT_FRAME_INFO = 11,
            MPV_RENDER_PARAM_BLOCK_FOR_TARGET_TIME = 12,
            MPV_RENDER_PARAM_SKIP_RENDERING = 13,
            MPV_RENDER_PARAM_DRM_DISPLAY = 14,
            MPV_RENDER_PARAM_DRM_DRAW_SURFACE_SIZE = 15,
            MPV_RENDER_PARAM_DRM_DISPLAY_V2 = 16,
            MPV_RENDER_PARAM_SW_SIZE = 17,
            MPV_RENDER_PARAM_SW_FORMAT = 18,
            MPV_RENDER_PARAM_SW_STRIDE = 19,
            MPV_RENDER_PARAM_SW_POINTER = 20;

    public static final String MPV_RENDER_API_TYPE_OPENGL = "opengl";
    public static final String MPV_RENDER_API_TYPE_SW = "sw";

    public static long
            MPV_RENDER_FRAME_INFO_PRESENT = 1,
            MPV_RENDER_FRAME_INFO_REDRAW = 1 << 1,
            MPV_RENDER_FRAME_INFO_REPEAT = 1 << 2,
            MPV_RENDER_FRAME_INFO_BLOCK_VSYNC = 1 << 3,
            MPV_RENDER_UPDATE_FRAME = 1;

    public static final StructLayout MPV_NODE_LAYOUT = MemoryLayout.structLayout(
            MemoryLayout.unionLayout(
                    ValueLayout.ADDRESS.withName("string"),
                    ValueLayout.JAVA_INT.withName("flag"),
                    ValueLayout.JAVA_LONG.withName("int64"),
                    ValueLayout.JAVA_DOUBLE.withName("double_"),
                    ValueLayout.ADDRESS.withName("list"),
                    ValueLayout.ADDRESS.withName("ba")
            ).withName("u"),
            ValueLayout.JAVA_INT.withName("format"),
            MemoryLayout.paddingLayout(4)
    ).withName("mpv_node");

    public static final StructLayout MPV_NODE_LIST_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("num"),
            MemoryLayout.paddingLayout(4),
            ValueLayout.ADDRESS.withName("values"),
            ValueLayout.ADDRESS.withName("keys")
    ).withName("mpv_node_list");

    public static final StructLayout MPV_BYTE_ARRAY_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.ADDRESS.withName("data"),
            ValueLayout.JAVA_LONG.withName("size")
    ).withName("mpv_byte_array");

    public static final StructLayout MPV_EVENT_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("event_id"),
            ValueLayout.JAVA_INT.withName("error"),
            ValueLayout.JAVA_LONG.withName("reply_userdata"),
            ValueLayout.ADDRESS.withName("data")
    ).withName("mpv_event");

    public static final StructLayout MPV_EVENT_PROPERTY_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.ADDRESS.withName("name"),
            ValueLayout.JAVA_INT.withName("format"),
            MemoryLayout.paddingLayout(4),
            ValueLayout.ADDRESS.withName("data")
    ).withName("mpv_event_property");

    public static final StructLayout MPV_EVENT_LOG_MESSAGE_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.ADDRESS.withName("prefix"),
            ValueLayout.ADDRESS.withName("level"),
            ValueLayout.ADDRESS.withName("text"),
            ValueLayout.JAVA_INT.withName("log_level"),
            MemoryLayout.paddingLayout(4)
    ).withName("mpv_event_log_message");

    public static final StructLayout MPV_EVENT_START_FILE_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.JAVA_LONG.withName("playlist_entry_id")
    ).withName("mpv_event_start_file");

    public static final StructLayout MPV_EVENT_END_FILE_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("reason"),
            ValueLayout.JAVA_INT.withName("error"),
            ValueLayout.JAVA_LONG.withName("playlist_entry_id"),
            ValueLayout.JAVA_LONG.withName("playlist_insert_id"),
            ValueLayout.JAVA_INT.withName("playlist_insert_num_entries"),
            MemoryLayout.paddingLayout(4)
    ).withName("mpv_event_end_file");

    public static final StructLayout MPV_EVENT_CLIENT_MESSAGE_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("num_args"),
            MemoryLayout.paddingLayout(4),
            ValueLayout.ADDRESS.withName("args")
    ).withName("mpv_event_client_message");

    public static final StructLayout MPV_EVENT_HOOK_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.ADDRESS.withName("name"),
            ValueLayout.JAVA_LONG.withName("id")
    ).withName("mpv_event_hook");

    public static final StructLayout MPV_EVENT_COMMAND_LAYOUT = MemoryLayout.structLayout(
            MPV_NODE_LAYOUT.withName("result")
    ).withName("mpv_event_command");

    public static final StructLayout MPV_RENDER_PARAM_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("type"),
            MemoryLayout.paddingLayout(4),
            ValueLayout.ADDRESS.withName("data")
    ).withName("mpv_render_param");

    public static final StructLayout MPV_RENDER_FRAME_INFO_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.JAVA_LONG.withName("flags"),
            ValueLayout.JAVA_LONG.withName("target_time")
    ).withName("mpv_render_frame_info");

    public static final StructLayout MPV_OPENGL_INIT_PARAMS_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.ADDRESS.withName("get_proc_address"),
            ValueLayout.ADDRESS.withName("get_proc_address_ctx")
    ).withName("mpv_opengl_init_params");

    public static final StructLayout MPV_OPENGL_FBO_LAYOUT = MemoryLayout.structLayout(
            ValueLayout.JAVA_INT.withName("fbo"),
            ValueLayout.JAVA_INT.withName("w"),
            ValueLayout.JAVA_INT.withName("h"),
            ValueLayout.JAVA_INT.withName("internal_format")
    ).withName("mpv_opengl_fbo");

    private static final MethodHandle SETLOCALE = LINKER.downcallHandle(
            LIBC.findOrThrow("setlocale"),
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_CLIENT_API_VERSION = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_client_api_version"),
            FunctionDescriptor.of(ValueLayout.JAVA_LONG)
    );
    private static final MethodHandle MPV_ERROR_STRING = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_error_string"),
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.JAVA_INT)
    );
    private static final MethodHandle MPV_FREE = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_free"),
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_CLIENT_NAME = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_client_name"),
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_CLIENT_ID = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_client_id"),
            FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_CREATE = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_create"),
            FunctionDescriptor.of(ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_INITIALIZE = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_initialize"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_DESTROY = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_destroy"),
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_TERMINATE_DESTROY = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_terminate_destroy"),
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_CREATE_CLIENT = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_create_client"),
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_CREATE_WEAK_CLIENT = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_create_weak_client"),
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_LOAD_CONFIG_FILE = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_load_config_file"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_GET_TIME_NS = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_get_time_ns"),
            FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_GET_TIME_US = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_get_time_us"),
            FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_FREE_NODE_CONTENTS = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_free_node_contents"),
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_SET_OPTION = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_set_option"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_SET_OPTION_STRING = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_set_option_string"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_COMMAND = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_command"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_COMMAND_NODE = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_command_node"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_COMMAND_RET = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_command_ret"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_COMMAND_STRING = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_command_string"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_COMMAND_ASYNC = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_command_async"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_COMMAND_NODE_ASYNC = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_command_node_async"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_ABORT_ASYNC_COMMAND = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_abort_async_command"),
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_LONG)
    );
    private static final MethodHandle MPV_SET_PROPERTY = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_set_property"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_SET_PROPERTY_STRING = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_set_property_string"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_DEL_PROPERTY = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_del_property"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_SET_PROPERTY_ASYNC = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_set_property_async"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_GET_PROPERTY = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_get_property"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_GET_PROPERTY_STRING = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_get_property_string"),
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_GET_PROPERTY_OSD_STRING = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_get_property_osd_string"),
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_GET_PROPERTY_ASYNC = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_get_property_async"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT)
    );
    private static final MethodHandle MPV_OBSERVE_PROPERTY = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_observe_property"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT)
    );
    private static final MethodHandle MPV_UNOBSERVE_PROPERTY = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_unobserve_property"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG)
    );
    private static final MethodHandle MPV_EVENT_NAME = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_event_name"),
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.JAVA_INT)
    );
    private static final MethodHandle MPV_EVENT_TO_NODE = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_event_to_node"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_REQUEST_EVENT = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_request_event"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT)
    );
    private static final MethodHandle MPV_REQUEST_LOG_MESSAGES = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_request_log_messages"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_WAIT_EVENT = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_wait_event"),
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_DOUBLE)
    );
    private static final MethodHandle MPV_WAKEUP = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_wakeup"),
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_SET_WAKEUP_CALLBACK = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_set_wakeup_callback"),
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_WAIT_ASYNC_REQUESTS = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_wait_async_requests"),
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_HOOK_ADD = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_hook_add"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT)
    );
    private static final MethodHandle MPV_HOOK_CONTINUE = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_hook_continue"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG)
    );
    private static final MethodHandle MPV_GET_WAKEUP_PIPE = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_get_wakeup_pipe"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_RENDER_CONTEXT_CREATE = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_render_context_create"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_RENDER_CONTEXT_SET_PARAMETER = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_render_context_set_parameter"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_RENDER_CONTEXT_GET_INFO = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_render_context_get_info"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_RENDER_CONTEXT_SET_UPDATE_CALLBACK = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_render_context_set_update_callback"),
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_RENDER_CONTEXT_UPDATE = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_render_context_update"),
            FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_RENDER_CONTEXT_RENDER = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_render_context_render"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_RENDER_CONTEXT_REPORT_SWAP = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_render_context_report_swap"),
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS)
    );
    private static final MethodHandle MPV_RENDER_CONTEXT_FREE = LINKER.downcallHandle(
            LOOKUP.findOrThrow("mpv_render_context_free"),
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS)
    );

    static {
        safeGet(() -> (MemorySegment) SETLOCALE
                .invokeExact((int) 1, (MemorySegment) Arena.global().allocateFrom("C")));
    }

    public static long mpv_client_api_version() {
        return safeGet(() -> (long) MPV_CLIENT_API_VERSION.invokeExact());
    }

    public static String mpv_error_string(int error) {
        return safeGet(() -> toJavaString((MemorySegment) MPV_ERROR_STRING.invokeExact((int) error)));
    }

    public static void mpv_free(MemorySegment data) {
        safeRun(() -> {
            MPV_FREE.invokeExact((MemorySegment) data);
        });
    }

    public static String mpv_client_name(MemorySegment ctx) {
        return safeGet(() -> toJavaString((MemorySegment) MPV_CLIENT_NAME.invokeExact((MemorySegment) ctx)));
    }

    public static long mpv_client_id(MemorySegment ctx) {
        return safeGet(() -> (long) MPV_CLIENT_ID.invokeExact((MemorySegment) ctx));
    }

    public static MemorySegment mpv_create() {
        return safeGet(() -> (MemorySegment) MPV_CREATE.invokeExact());
    }

    public static int mpv_initialize(MemorySegment ctx) {
        return safeGet(() -> (int) MPV_INITIALIZE.invokeExact((MemorySegment) ctx));
    }

    public static void mpv_destroy(MemorySegment ctx) {
        safeRun(() -> {
            MPV_DESTROY.invokeExact((MemorySegment) ctx);
        });
    }

    public static void mpv_terminate_destroy(MemorySegment ctx) {
        safeRun(() -> {
            MPV_TERMINATE_DESTROY.invokeExact((MemorySegment) ctx);
        });
    }

    public static MemorySegment mpv_create_client(MemorySegment ctx, String name) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (MemorySegment) MPV_CREATE_CLIENT.invokeExact(
                    (MemorySegment) ctx, (MemorySegment) arena.allocateFrom(name)));
        }
    }

    public static MemorySegment mpv_create_weak_client(MemorySegment ctx, String name) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (MemorySegment) MPV_CREATE_WEAK_CLIENT.invokeExact(
                    (MemorySegment) ctx, (MemorySegment) arena.allocateFrom(name)));
        }
    }

    public static int mpv_load_config_file(MemorySegment ctx, String filename) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_LOAD_CONFIG_FILE.invokeExact(
                    (MemorySegment) ctx, (MemorySegment) arena.allocateFrom(filename)));
        }
    }

    public static long mpv_get_time_ns(MemorySegment ctx) {
        return safeGet(() -> (long) MPV_GET_TIME_NS.invokeExact((MemorySegment) ctx));
    }

    public static long mpv_get_time_us(MemorySegment ctx) {
        return safeGet(() -> (long) MPV_GET_TIME_US.invokeExact((MemorySegment) ctx));
    }

    public static void mpv_free_node_contents(MemorySegment node) {
        safeRun(() -> {
            MPV_FREE_NODE_CONTENTS.invokeExact((MemorySegment) node);
        });
    }

    public static int mpv_set_option(MemorySegment ctx, String name, int format, MemorySegment data) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_SET_OPTION.invokeExact(
                    (MemorySegment) ctx, (MemorySegment) arena.allocateFrom(name), (int) format, (MemorySegment) data));
        }
    }

    public static int mpv_set_option_string(MemorySegment ctx, String name, String data) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_SET_OPTION_STRING.invokeExact(
                    (MemorySegment) ctx,
                    (MemorySegment) arena.allocateFrom(name),
                    (MemorySegment) (data == null ? MemorySegment.NULL : arena.allocateFrom(data))));
        }
    }

    public static int mpv_command(MemorySegment ctx, String... args) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_COMMAND.invokeExact((MemorySegment) ctx, (MemorySegment) allocateArgs(arena, args)));
        }
    }

    public static int mpv_command_node(MemorySegment ctx, MemorySegment args, MemorySegment result) {
        return safeGet(() -> (int) MPV_COMMAND_NODE.invokeExact(
                (MemorySegment) ctx, (MemorySegment) args, (MemorySegment) result));
    }

    public static int mpv_command_ret(MemorySegment ctx, String[] args, MemorySegment result) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_COMMAND_RET.invokeExact(
                    (MemorySegment) ctx, (MemorySegment) allocateArgs(arena, args), (MemorySegment) result));
        }
    }

    public static int mpv_command_string(MemorySegment ctx, String args) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_COMMAND_STRING.invokeExact(
                    (MemorySegment) ctx, (MemorySegment) arena.allocateFrom(args)));
        }
    }

    public static int mpv_command_async(MemorySegment ctx, long reply_userdata, String... args) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_COMMAND_ASYNC.invokeExact(
                    (MemorySegment) ctx, (long) reply_userdata, (MemorySegment) allocateArgs(arena, args)));
        }
    }

    public static int mpv_command_node_async(MemorySegment ctx, long reply_userdata, MemorySegment args) {
        return safeGet(() -> (int) MPV_COMMAND_NODE_ASYNC.invokeExact(
                (MemorySegment) ctx, (long) reply_userdata, (MemorySegment) args));
    }

    public static void mpv_abort_async_command(MemorySegment ctx, long reply_userdata) {
        safeRun(() -> {
            MPV_ABORT_ASYNC_COMMAND.invokeExact((MemorySegment) ctx, (long) reply_userdata);
        });
    }

    public static int mpv_set_property(MemorySegment ctx, String name, int format, MemorySegment data) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_SET_PROPERTY.invokeExact(
                    (MemorySegment) ctx, (MemorySegment) arena.allocateFrom(name), (int) format, (MemorySegment) data));
        }
    }

    public static int mpv_set_property_string(MemorySegment ctx, String name, String data) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_SET_PROPERTY_STRING.invokeExact(
                    (MemorySegment) ctx,
                    (MemorySegment) arena.allocateFrom(name),
                    (MemorySegment) (data == null ? MemorySegment.NULL : arena.allocateFrom(data))));
        }
    }

    public static int mpv_del_property(MemorySegment ctx, String name) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_DEL_PROPERTY.invokeExact(
                    (MemorySegment) ctx, (MemorySegment) arena.allocateFrom(name)));
        }
    }

    public static int mpv_set_property_async(MemorySegment ctx, long reply_userdata, String name, int format, MemorySegment data) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_SET_PROPERTY_ASYNC.invokeExact(
                    (MemorySegment) ctx, (long) reply_userdata,
                    (MemorySegment) arena.allocateFrom(name), (int) format, (MemorySegment) data));
        }
    }

    public static int mpv_get_property(MemorySegment ctx, String name, int format, MemorySegment data) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_GET_PROPERTY.invokeExact(
                    (MemorySegment) ctx, (MemorySegment) arena.allocateFrom(name), (int) format, (MemorySegment) data));
        }
    }

    public static MemorySegment mpv_get_property_string(MemorySegment ctx, String name) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (MemorySegment) MPV_GET_PROPERTY_STRING.invokeExact(
                    (MemorySegment) ctx, (MemorySegment) arena.allocateFrom(name)));
        }
    }

    public static MemorySegment mpv_get_property_osd_string(MemorySegment ctx, String name) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (MemorySegment) MPV_GET_PROPERTY_OSD_STRING.invokeExact(
                    (MemorySegment) ctx, (MemorySegment) arena.allocateFrom(name)));
        }
    }

    public static int mpv_get_property_async(MemorySegment ctx, long reply_userdata, String name, int format) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_GET_PROPERTY_ASYNC.invokeExact(
                    (MemorySegment) ctx, (long) reply_userdata,
                    (MemorySegment) arena.allocateFrom(name), (int) format));
        }
    }

    public static int mpv_observe_property(MemorySegment ctx, long reply_userdata, String name, int format) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_OBSERVE_PROPERTY.invokeExact(
                    (MemorySegment) ctx, (long) reply_userdata,
                    (MemorySegment) arena.allocateFrom(name), (int) format));
        }
    }

    public static int mpv_unobserve_property(MemorySegment ctx, long registered_reply_userdata) {
        return safeGet(() -> (int) MPV_UNOBSERVE_PROPERTY.invokeExact(
                (MemorySegment) ctx, (long) registered_reply_userdata));
    }

    public static String mpv_event_name(int event) {
        return safeGet(() -> toJavaString((MemorySegment) MPV_EVENT_NAME.invokeExact((int) event)));
    }

    public static int mpv_event_to_node(MemorySegment dst, MemorySegment src) {
        return safeGet(() -> (int) MPV_EVENT_TO_NODE.invokeExact((MemorySegment) dst, (MemorySegment) src));
    }

    public static int mpv_request_event(MemorySegment ctx, int event, int enable) {
        return safeGet(() -> (int) MPV_REQUEST_EVENT.invokeExact(
                (MemorySegment) ctx, (int) event, (int) enable));
    }

    public static int mpv_request_log_messages(MemorySegment ctx, String min_level) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_REQUEST_LOG_MESSAGES.invokeExact(
                    (MemorySegment) ctx, (MemorySegment) arena.allocateFrom(min_level)));
        }
    }

    public static MemorySegment mpv_wait_event(MemorySegment ctx, double timeout) {
        return safeGet(() -> ((MemorySegment) MPV_WAIT_EVENT.invokeExact((MemorySegment) ctx, (double) timeout))
                .reinterpret(MPV_EVENT_LAYOUT.byteSize()));
    }

    public static void mpv_wakeup(MemorySegment ctx) {
        safeRun(() -> {
            MPV_WAKEUP.invokeExact((MemorySegment) ctx);
        });
    }

    public static void mpv_set_wakeup_callback(MemorySegment ctx, MemorySegment cb, MemorySegment d) {
        safeRun(() -> {
            MPV_SET_WAKEUP_CALLBACK.invokeExact((MemorySegment) ctx, (MemorySegment) cb, (MemorySegment) d);
        });
    }

    public static void mpv_wait_async_requests(MemorySegment ctx) {
        safeRun(() -> {
            MPV_WAIT_ASYNC_REQUESTS.invokeExact((MemorySegment) ctx);
        });
    }

    public static int mpv_hook_add(MemorySegment ctx, long reply_userdata, String name, int priority) {
        try (Arena arena = Arena.ofConfined()) {
            return safeGet(() -> (int) MPV_HOOK_ADD.invokeExact(
                    (MemorySegment) ctx, (long) reply_userdata,
                    (MemorySegment) arena.allocateFrom(name), (int) priority));
        }
    }

    public static int mpv_hook_continue(MemorySegment ctx, long id) {
        return safeGet(() -> (int) MPV_HOOK_CONTINUE.invokeExact((MemorySegment) ctx, (long) id));
    }

    public static int mpv_get_wakeup_pipe(MemorySegment ctx) {
        return safeGet(() -> (int) MPV_GET_WAKEUP_PIPE.invokeExact((MemorySegment) ctx));
    }

    public static int mpv_render_context_create(MemorySegment res, MemorySegment mpv, MemorySegment params) {
        return safeGet(() -> (int) MPV_RENDER_CONTEXT_CREATE.invokeExact(
                (MemorySegment) res, (MemorySegment) mpv, (MemorySegment) params));
    }

    public static int mpv_render_context_create(MemorySegment res, MemorySegment mpv, String apiType) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment params = arena.allocate(MPV_RENDER_PARAM_LAYOUT, 2L);
            params.set(ValueLayout.JAVA_INT, 0, MPV_RENDER_PARAM_API_TYPE);
            params.set(ValueLayout.ADDRESS, 8, arena.allocateFrom(apiType));
            return safeGet(() -> (int) MPV_RENDER_CONTEXT_CREATE.invokeExact(
                    (MemorySegment) res, (MemorySegment) mpv, (MemorySegment) params));
        }
    }

    public static int mpv_render_context_set_parameter(MemorySegment ctx, MemorySegment param) {
        return safeGet(() -> (int) MPV_RENDER_CONTEXT_SET_PARAMETER.invokeExact(
                (MemorySegment) ctx, (MemorySegment) param));
    }

    public static int mpv_render_context_get_info(MemorySegment ctx, MemorySegment param) {
        return safeGet(() -> (int) MPV_RENDER_CONTEXT_GET_INFO.invokeExact(
                (MemorySegment) ctx, (MemorySegment) param));
    }

    public static void mpv_render_context_set_update_callback(MemorySegment ctx, MemorySegment callback, MemorySegment callback_ctx) {
        safeRun(() -> {
            MPV_RENDER_CONTEXT_SET_UPDATE_CALLBACK.invokeExact(
                    (MemorySegment) ctx, (MemorySegment) callback, (MemorySegment) callback_ctx);
        });
    }

    public static long mpv_render_context_update(MemorySegment ctx) {
        return safeGet(() -> (long) MPV_RENDER_CONTEXT_UPDATE.invokeExact((MemorySegment) ctx));
    }

    public static int mpv_render_context_render(MemorySegment ctx, MemorySegment params) {
        return safeGet(() -> (int) MPV_RENDER_CONTEXT_RENDER.invokeExact(
                (MemorySegment) ctx, (MemorySegment) params));
    }

    public static void mpv_render_context_report_swap(MemorySegment ctx) {
        safeRun(() -> {
            MPV_RENDER_CONTEXT_REPORT_SWAP.invokeExact((MemorySegment) ctx);
        });
    }

    public static void mpv_render_context_free(MemorySegment ctx) {
        safeRun(() -> {
            MPV_RENDER_CONTEXT_FREE.invokeExact((MemorySegment) ctx);
        });
    }

    private static Path locateNativeLib() {
        String path = Platform.detect().libPath();
        URL url = Objects.requireNonNull(Mpv4j.class.getResource("/native/" + path), "libmpv resource not found");
        try {
            if ("file".equals(url.getProtocol()) && Files.exists(Paths.get(url.getPath()))) {
                return Paths.get(url.getPath());
            }
            Path tmp = Files.createTempFile("mpv4j-", path.replace('/', '_'));
            tmp.toFile().deleteOnExit();
            try (InputStream in = url.openStream()) {
                Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            }
            return tmp;
        } catch (IOException e) {
            throw new RuntimeException("failed to extract libmpv", e);
        }
    }

    private enum Platform {
        LINUX_X86_64("linux-x86_64/libmpv.so.2.5.0"),
        WINDOWS_X86_64("windows_x86_64/libmpv-2.dll");

        private final String libPath;

        Platform(String libPath) {
            this.libPath = libPath;
        }

        public String libPath() {
            return libPath;
        }

        public static Platform detect() {
            String os = System.getProperty("os.name").toLowerCase();
            String arch = System.getProperty("os.arch").toLowerCase();

            boolean x64 = arch.equals("amd64") || arch.equals("x86_64");
            boolean arm64 = arch.equals("aarch64") || arch.equals("arm64");

            if (os.contains("linux") && x64) {
                return LINUX_X86_64;
            }

            if (os.contains("windows") && x64) {
                return WINDOWS_X86_64;
            }

            throw new UnsupportedOperationException(
                    "Unsupported platform: os=" + os + ", arch=" + arch
            );
        }
    }

    private static MemorySegment allocateArgs(Arena arena, String[] args) {
        MemorySegment array = arena.allocate(ValueLayout.ADDRESS, args.length + 1L);
        for (int i = 0; i < args.length; i++) {
            array.setAtIndex(ValueLayout.ADDRESS, i, arena.allocateFrom(args[i]));
        }
        return array;
    }

    private static String toJavaString(MemorySegment seg) {
        return seg.address() == 0 ? null : seg.reinterpret(Long.MAX_VALUE).getString(0);
    }

    private static <T> T safeGet(UncheckedSupplier<T> supplier) {
        try {
            return supplier.get();
        } catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }

    private static void safeRun(UncheckedRunnable runnable) {
        try {
            runnable.run();
        } catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }

    interface UncheckedSupplier<T> {
        T get() throws Throwable;
    }

    interface UncheckedRunnable {
        void run() throws Throwable;
    }
}
