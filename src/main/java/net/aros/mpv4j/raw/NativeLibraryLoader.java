package net.aros.mpv4j.raw;

import java.io.IOException;
import java.io.InputStream;
import java.lang.foreign.Arena;
import java.lang.foreign.SymbolLookup;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

final class NativeLibraryLoader {
    private NativeLibraryLoader() {
    }

    static SymbolLookup load(Arena arena) {
        return load(arena, System.getProperty("mpv4j.library.path"),
                System.getProperty("os.name"), System.getProperty("os.arch"));
    }

    static SymbolLookup load(Arena arena, String explicitPath, String os, String arch) {
        if (explicitPath != null && !explicitPath.isBlank()) {
            Path path = Path.of(explicitPath).toAbsolutePath().normalize();
            try {
                return SymbolLookup.libraryLookup(path, arena);
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("Cannot load libmpv from " + path, e);
            }
        }

        String osName = os.toLowerCase(Locale.ROOT);
        if (osName.startsWith("linux")) {
            try {
                return SymbolLookup.libraryLookup("libmpv.so.2", arena);
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("Cannot load system libmpv.so.2. "
                        + "Install the libmpv runtime package or set "
                        + "-Dmpv4j.library.path=/absolute/path/to/libmpv.so.2", e);
            }
        }

        String architecture = arch.toLowerCase(Locale.ROOT);
        if (osName.startsWith("windows")
                && (architecture.equals("amd64") || architecture.equals("x86_64"))) {
            Path path = locateBundledLibrary("/native/windows-x86_64/libmpv-2.dll");
            try {
                return SymbolLookup.libraryLookup(path, arena);
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("Cannot load bundled libmpv from " + path
                        + ". Check its dependencies or set -Dmpv4j.library.path=<path>", e);
            }
        }

        throw new UnsupportedOperationException("Unsupported platform: os=" + os + ", arch=" + arch
                + ". Set -Dmpv4j.library.path=<path> to use your own libmpv build.");
    }

    static Path locateBundledLibrary(String resource) {
        URL url = NativeLibraryLoader.class.getResource(resource);
        if (url == null) {
            throw new IllegalStateException("libmpv resource not found: " + resource);
        }
        try {
            if ("file".equals(url.getProtocol())) {
                return Path.of(url.toURI());
            }
            Path tmp = Files.createTempFile("mpv4j-", ".dll");
            tmp.toFile().deleteOnExit();
            try (InputStream in = url.openStream()) {
                Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            }
            return tmp;
        } catch (IOException | URISyntaxException e) {
            throw new IllegalStateException("Failed to extract libmpv resource: " + resource, e);
        }
    }
}
