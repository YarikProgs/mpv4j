package net.aros.mpv4j;

import net.aros.mpv4j.raw.LibMpv;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.file.Files;
import java.nio.file.Path;

import static net.aros.mpv4j.raw.LibMpv.MPV_ERROR_INVALID_PARAMETER;
import static net.aros.mpv4j.raw.LibMpv.MPV_ERROR_SUCCESS;
import static org.junit.jupiter.api.Assertions.*;

class CoreApiTest extends MpvTestBase {

    @Test
    void clientApiVersion() {
        long version = LibMpv.mpv_client_api_version();
        assertTrue(version >= ((2L << 16) | 5L), "unexpected api version: " + version);
    }

    @Test
    void errorString() {
        assertEquals("success", LibMpv.mpv_error_string(MPV_ERROR_SUCCESS));
        assertEquals("option not found", LibMpv.mpv_error_string(LibMpv.MPV_ERROR_OPTION_NOT_FOUND));
        assertEquals("unknown error", LibMpv.mpv_error_string(-9999));
    }

    @Test
    void freeNull() {
        LibMpv.mpv_free(MemorySegment.NULL);
    }

    @Test
    void clientName() {
        String name = LibMpv.mpv_client_name(ctx);
        assertNotNull(name);
        assertFalse(name.isEmpty());
    }

    @Test
    void clientId() {
        assertTrue(LibMpv.mpv_client_id(ctx) > 0);
    }

    @Test
    void createClient() {
        MemorySegment client = LibMpv.mpv_create_client(ctx, "mpv4j_test");
        assertNotNull(client);
        assertNotEquals(0L, client.address());
        assertEquals("mpv4j_test", LibMpv.mpv_client_name(client));
        LibMpv.mpv_destroy(client);
    }

    @Test
    void createWeakClient() {
        MemorySegment client = LibMpv.mpv_create_weak_client(ctx, "mpv4j_weak");
        assertNotNull(client);
        assertNotEquals(0L, client.address());
        assertEquals("mpv4j_weak", LibMpv.mpv_client_name(client));
        LibMpv.mpv_destroy(client);
    }

    @Test
    void loadConfigFile(@TempDir Path dir) throws Exception {
        Path cfg = dir.resolve("mpv.conf");
        Files.writeString(cfg, "volume=33\n");
        MemorySegment probe = LibMpv.mpv_create();
        assertNotNull(probe);
        try (Arena arena = Arena.ofConfined()) {
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_load_config_file(probe, cfg.toString()));
            assertEquals(MPV_ERROR_INVALID_PARAMETER,
                    LibMpv.mpv_load_config_file(probe, dir.resolve("missing.conf").toString()));

            MemorySegment out = arena.allocate(ValueLayout.JAVA_DOUBLE);
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_initialize(probe));
            assertEquals(MPV_ERROR_SUCCESS, LibMpv.mpv_get_property(probe, "volume", LibMpv.MPV_FORMAT_DOUBLE, out));
            assertEquals(33.0, out.get(ValueLayout.JAVA_DOUBLE, 0));
        } finally {
            LibMpv.mpv_destroy(probe);
        }
    }

    @Test
    void getTimeNs() {
        long t1 = LibMpv.mpv_get_time_ns(ctx);
        long t2 = LibMpv.mpv_get_time_ns(ctx);
        assertTrue(t1 > 0);
        assertTrue(t2 >= t1);
    }

    @Test
    void getTimeUs() {
        long t1 = LibMpv.mpv_get_time_us(ctx);
        long t2 = LibMpv.mpv_get_time_us(ctx);
        assertTrue(t1 > 0);
        assertTrue(t2 >= t1);
    }

    @Test
    void freeNodeContentsOnEmptyNode() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment node = arena.allocate(LibMpv.MPV_NODE_LAYOUT);
            assertEquals(0, node.get(ValueLayout.JAVA_INT, MpvTestUtil.NODE_FORMAT));
            LibMpv.mpv_free_node_contents(node);
        }
    }

    @Test
    void freeNodeContentsOnRealNode() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment node = arena.allocate(LibMpv.MPV_NODE_LAYOUT);
            assertEquals(MPV_ERROR_SUCCESS,
                    LibMpv.mpv_get_property(ctx, "mpv-version", LibMpv.MPV_FORMAT_NODE, node));
            assertEquals(LibMpv.MPV_FORMAT_STRING, node.get(ValueLayout.JAVA_INT, MpvTestUtil.NODE_FORMAT));
            assertTrue(MpvTestUtil.nodeAsString(node).contains("mpv"));
            LibMpv.mpv_free_node_contents(node);
        }
    }

    @Test
    void destroyUninitialized() {
        MemorySegment probe = LibMpv.mpv_create();
        assertNotNull(probe);
        LibMpv.mpv_destroy(probe);
    }

    @Test
    void terminateDestroy() {
        LibMpv.mpv_terminate_destroy(ctx);
        destroyed = true;
    }

    @Test
    void getWakeupPipe() {
        int fd = LibMpv.mpv_get_wakeup_pipe(ctx);
        assertTrue(fd >= -1);
    }
}
