package net.aros.mpv4j.mpv;

public record MpvFrameInfo(boolean present, boolean redraw, boolean repeat, boolean blockVsync, long targetTime) {
}
