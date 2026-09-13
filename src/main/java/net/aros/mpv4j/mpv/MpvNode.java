package net.aros.mpv4j.mpv;

import net.aros.mpv4j.raw.LibMpv;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/**
 * A view over a mpv_node owned by libmpv. Valid only inside the
 * {@link MpvProps#getProperty(Mpv, String, java.util.function.Function)} mapper call.
 */
public final class MpvNode {
    private final MemorySegment node;

    MpvNode(MemorySegment node) {
        this.node = node;
    }

    public MpvFormat format() {
        return MpvFormat.of(node.get(ValueLayout.JAVA_INT, LibMpvLayoutOffsets.NODE_FORMAT));
    }

    public boolean asFlag() {
        require(MpvFormat.FLAG);
        return node.get(ValueLayout.JAVA_INT, LibMpvLayoutOffsets.NODE_U) != 0;
    }

    public long asInt64() {
        require(MpvFormat.INT64);
        return node.get(ValueLayout.JAVA_LONG, LibMpvLayoutOffsets.NODE_U);
    }

    public double asDouble() {
        require(MpvFormat.DOUBLE);
        return node.get(ValueLayout.JAVA_DOUBLE, LibMpvLayoutOffsets.NODE_U);
    }

    public String asString() {
        require(MpvFormat.STRING);
        return node.get(ValueLayout.ADDRESS, LibMpvLayoutOffsets.NODE_U).reinterpret(Long.MAX_VALUE).getString(0);
    }

    public byte[] asByteArray() {
        require(MpvFormat.BYTE_ARRAY);
        MemorySegment byteArray = node.get(ValueLayout.ADDRESS, LibMpvLayoutOffsets.NODE_U)
                .reinterpret(LibMpv.MPV_BYTE_ARRAY_LAYOUT.byteSize());
        MemorySegment data = byteArray.get(ValueLayout.ADDRESS, 0);
        long size = byteArray.get(ValueLayout.JAVA_LONG, 8);
        if (size <= 0) return new byte[0];
        return data.reinterpret(size).toArray(ValueLayout.JAVA_BYTE);
    }

    public int size() {
        requireAnyOf(MpvFormat.NODE_ARRAY, MpvFormat.NODE_MAP);
        return list().get(ValueLayout.JAVA_INT, LibMpvLayoutOffsets.NODE_LIST_NUM);
    }

    public MpvNode valueAt(int index) {
        int count = size();
        if (index < 0 || index >= count) throw new IndexOutOfBoundsException("index " + index + " of " + count);
        return new MpvNode(values(count).asSlice((long) index * LibMpv.MPV_NODE_LAYOUT.byteSize()));
    }

    public String keyAt(int index) {
        int count = size();
        if (index < 0 || index >= count) throw new IndexOutOfBoundsException("index " + index + " of " + count);
        MemorySegment keys = keys(count);
        MemorySegment key = keys.getAtIndex(ValueLayout.ADDRESS, index);
        return key.reinterpret(Long.MAX_VALUE).getString(0);
    }

    public MpvNode get(String key) {
        require(MpvFormat.NODE_MAP);
        int count = size();
        MemorySegment values = values(count);
        MemorySegment keys = keys(count);
        for (int i = 0; i < count; i++) {
            MemorySegment keySeg = keys.getAtIndex(ValueLayout.ADDRESS, i);
            if (keySeg.reinterpret(Long.MAX_VALUE).getString(0).equals(key)) {
                return new MpvNode(values.asSlice((long) i * LibMpv.MPV_NODE_LAYOUT.byteSize()));
            }
        }
        return null;
    }

    private MemorySegment list() {
        return node.get(ValueLayout.ADDRESS, LibMpvLayoutOffsets.NODE_U)
                .reinterpret(LibMpv.MPV_NODE_LIST_LAYOUT.byteSize());
    }

    private MemorySegment values(int count) {
        return list().get(ValueLayout.ADDRESS, LibMpvLayoutOffsets.NODE_LIST_VALUES)
                .reinterpret((long) count * LibMpv.MPV_NODE_LAYOUT.byteSize());
    }

    private MemorySegment keys(int count) {
        return list().get(ValueLayout.ADDRESS, LibMpvLayoutOffsets.NODE_LIST_KEYS)
                .reinterpret((long) count * ValueLayout.ADDRESS.byteSize());
    }

    private void require(MpvFormat expected) {
        MpvFormat actual = format();
        if (actual != expected) throw new IllegalStateException("expected " + expected + " but was " + actual);
    }

    private void requireAnyOf(MpvFormat first, MpvFormat second) {
        MpvFormat actual = format();
        if (actual != first && actual != second) {
            throw new IllegalStateException("expected " + first + " or " + second + " but was " + actual);
        }
    }

    private static final class LibMpvLayoutOffsets {
        static final long NODE_U = 0;
        static final long NODE_FORMAT = 8;
        static final long NODE_LIST_NUM = 0;
        static final long NODE_LIST_VALUES = 8;
        static final long NODE_LIST_KEYS = 16;

        private LibMpvLayoutOffsets() {
        }
    }
}
