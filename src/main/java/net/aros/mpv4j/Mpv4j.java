package net.aros.mpv4j;

import net.aros.mpv4j.raw.LibMpv;

import java.lang.foreign.MemorySegment;

public class Mpv4j {
    static void main() {
        MemorySegment ctx = LibMpv.mpv_create();
        int errorCode = LibMpv.mpv_initialize(ctx);

        if (errorCode != LibMpv.MPV_ERROR_SUCCESS) {
            IO.println("Error! " + errorCode);
            return;
        }

        LibMpv.mpv_destroy(ctx);
    }
}
