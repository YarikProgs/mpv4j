# mpv4j

Java 25 bindings for libmpv. Run the JVM with
`--enable-native-access=ALL-UNNAMED` when using mpv4j on the classpath.

## Native library

- **Linux:** uses the system `libmpv.so.2` and its dependencies. Install the
  runtime package (for example, `sudo apt install libmpv2` on recent Debian/Ubuntu,
  or `sudo pacman -S mpv` on Arch Linux). No Linux binary is bundled.
- **Windows x86-64:** uses `libmpv-2.dll` bundled in the JAR. When necessary it is
  extracted to a temporary file before loading. Dependencies of that DLL must
  also be available on the machine.
- **Custom build:** on any platform, specify the library file with
  `-Dmpv4j.library.path=/absolute/path/to/libmpv.so.2` (or a Windows DLL path).
  This overrides both system and bundled loading. Relative paths are resolved
  against the working directory. No fallback is attempted if this file fails
  to load. Set the property before the first use of mpv4j.

The chosen library must export all functions bound by `LibMpv`, including
`mpv_get_time_ns`. The `libmpv.so.2` ABI name alone does not guarantee that an
older installed version provides every required function.
