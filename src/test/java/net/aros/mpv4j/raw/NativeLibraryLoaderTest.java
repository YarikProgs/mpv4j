package net.aros.mpv4j.raw;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.lang.foreign.Arena;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class NativeLibraryLoaderTest {
    @Test
    @EnabledOnOs(OS.LINUX)
    void loadsSystemLibraryWithoutBundledResource() {
        try (Arena arena = Arena.ofConfined()) {
            var lookup = NativeLibraryLoader.load(arena, null, "Linux", System.getProperty("os.arch"));
            assertTrue(lookup.find("mpv_create").isPresent());
        }
    }

    @Test
    @EnabledOnOs(OS.LINUX)
    void blankOverrideUsesSystemLibrary() {
        try (Arena arena = Arena.ofConfined()) {
            var lookup = NativeLibraryLoader.load(arena, " ", "Linux", System.getProperty("os.arch"));
            assertTrue(lookup.find("mpv_initialize").isPresent());
        }
    }

    @Test
    void explicitPathTakesPriorityAndDoesNotFallBack(@TempDir Path dir) {
        Path missing = dir.resolve("missing libmpv.dll");
        try (Arena arena = Arena.ofConfined()) {
            var error = assertThrows(IllegalStateException.class,
                    () -> NativeLibraryLoader.load(arena, missing.toString(), "Unknown", "unknown"));
            assertTrue(error.getMessage().contains(missing.toString()));
            assertInstanceOf(IllegalArgumentException.class, error.getCause());
        }
    }

    @Test
    void unsupportedPlatformExplainsOverride() {
        try (Arena arena = Arena.ofConfined()) {
            var error = assertThrows(UnsupportedOperationException.class,
                    () -> NativeLibraryLoader.load(arena, null, "Windows 11", "aarch64"));
            assertTrue(error.getMessage().contains("mpv4j.library.path"));
        }
    }

    @Test
    void missingResourceHasClearError() {
        var error = assertThrows(IllegalStateException.class,
                () -> NativeLibraryLoader.locateBundledLibrary("/missing-libmpv.dll"));
        assertTrue(error.getMessage().contains("/missing-libmpv.dll"));
    }

    @Test
    void fileResourceDecodesSpaces() throws Exception {
        Path path = NativeLibraryLoader.locateBundledLibrary("/native loader/placeholder.txt");
        assertEquals("placeholder", Files.readString(path).strip());
        assertTrue(path.toString().contains("native loader"));
    }
}
