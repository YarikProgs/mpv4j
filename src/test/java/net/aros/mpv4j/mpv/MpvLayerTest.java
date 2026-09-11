package net.aros.mpv4j.mpv;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static net.aros.mpv4j.mpv.MpvError.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MpvLayerTest {

    @Test
    void errorLookup() {
        assertEquals(MpvError.SUCCESS, MpvError.of(0));
        assertEquals(MpvError.SUCCESS, MpvError.of(17));
        assertEquals(MpvError.OPTION_NOT_FOUND, MpvError.of(-5));
        assertEquals(MpvError.GENERIC, MpvError.of(-20));
        assertEquals(-5, MpvError.OPTION_NOT_FOUND.code);
        assertEquals(MpvError.UNKNOWN, MpvError.of(-21));
        assertEquals(MpvError.UNKNOWN, MpvError.of(-9999));
    }

    @Test
    void lifecycle() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, mpv.initialize());
            assertNotNull(mpv.clientName());
            assertFalse(mpv.clientName().isEmpty());
            assertTrue(mpv.clientId() > 0);
        } finally {
            mpv.close();
        }
    }

    @Test
    void createFailsWithoutInitialize() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(MpvError.UNINITIALIZED, mpv.commandString("set volume 1"));
        } finally {
            mpv.close();
        }
    }

    @Test
    void propertyRoundtrip() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, mpv.initialize());

            assertEquals(SUCCESS, mpv.setProperty("pause", true));
            assertEquals(Boolean.TRUE, mpv.getPropertyFlag("pause"));
            assertEquals(SUCCESS, mpv.setProperty("pause", false));
            assertEquals(Boolean.FALSE, mpv.getPropertyFlag("pause"));

            assertEquals(SUCCESS, mpv.setProperty("volume", 42.5));
            assertEquals(42.5, mpv.getPropertyDouble("volume"));

            assertEquals(SUCCESS, mpv.setProperty("volume", 50L));
            assertEquals(50.0, mpv.getPropertyDouble("volume"));

            assertEquals(SUCCESS, mpv.setPropertyString("title", "hello"));
            assertEquals("hello", mpv.getPropertyString("title"));

            assertNull(mpv.getPropertyFlag("definitely-not-a-property"));
        } finally {
            mpv.close();
        }
    }

    @Test
    void commands() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, mpv.initialize());

            assertEquals(SUCCESS, mpv.command("set", "volume", "44"));
            assertEquals(44.0, mpv.getPropertyDouble("volume"));

            assertTrue(mpv.commandString("definitely-not-a-command") != SUCCESS);

            assertEquals(SUCCESS, mpv.commandAsync(7, "set", "volume", "45"));
            mpv.waitAsyncRequests();
            assertEquals(45.0, mpv.getPropertyDouble("volume"));
        } finally {
            mpv.close();
        }
    }

    @Test
    void events() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, mpv.initialize());
            assertEquals(SUCCESS, mpv.observeProperty(42, "pause", MpvFormat.FLAG));

            MpvEvent event = null;
            for (int i = 0; i < 20; i++) {
                MpvEvent current = mpv.waitForEvent(5);
                if (current.id() == MpvEventId.PROPERTY_CHANGE) {
                    event = current;
                    break;
                }
            }
            assertNotNull(event, "no MPV_EVENT_PROPERTY_CHANGE received");

            assertEquals(42, event.replyUserdata());
            assertEquals("pause", event.propertyName());
            assertEquals(MpvFormat.FLAG, event.propertyFormat());
            assertFalse(event.propertyFlag());

            assertTrue(mpv.unobserveProperty(42) >= 1);
        } finally {
            mpv.close();
        }
    }

    @Test
    void softwareRender() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, mpv.initialize());
            MpvRenderContext rc = MpvRenderContext.createSoftware(mpv);

            ByteBuffer direct = ByteBuffer.allocateDirect(64 * 64 * 4);
            assertEquals(SUCCESS, rc.renderToBuffer(direct, 64, 64, 256, "rgb0"));

            byte[] array = new byte[64 * 64 * 4];
            assertEquals(SUCCESS, rc.renderToBuffer(array, 64, 64, 256, "rgb0"));

            assertTrue(rc.updateFlags() >= 0);

            rc.close();
        } finally {
            mpv.close();
        }
    }

    @Test
    void clientHandles() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, mpv.initialize());

            Mpv child = mpv.createClient("mpv4j_child");
            assertEquals("mpv4j_child", child.clientName());
            assertNotEquals(mpv.clientId(), child.clientId());

            assertEquals(SUCCESS, child.observeProperty(99, "pause", MpvFormat.FLAG));
            assertEquals(SUCCESS, mpv.setProperty("pause", true));

            MpvEvent parentEvent = null;
            for (int i = 0; i < 20; i++) {
                MpvEvent current = mpv.waitForEvent(0.1);
                if (current.id() == MpvEventId.PROPERTY_CHANGE) {
                    parentEvent = current;
                    break;
                }
            }
            assertNull(parentEvent, "parent must not see child's observed property events");

            MpvEvent childEvent = null;
            for (int i = 0; i < 20; i++) {
                MpvEvent current = child.waitForEvent(5);
                if (current.id() == MpvEventId.PROPERTY_CHANGE) {
                    childEvent = current;
                    break;
                }
            }
            assertNotNull(childEvent, "child must receive its own property change events");
            assertEquals(99, childEvent.replyUserdata());
            assertTrue(childEvent.propertyFlag());

            child.close();

            assertEquals(SUCCESS, mpv.setProperty("volume", 33.0));
        } finally {
            mpv.close();
        }
    }

    @Test
    void weakClientHandles() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, mpv.initialize());

            Mpv weak = mpv.createWeakClient("mpv4j_weak");
            assertEquals("mpv4j_weak", weak.clientName());
            assertEquals(SUCCESS, weak.setProperty("volume", 60.0));
            assertEquals(60.0, mpv.getPropertyDouble("volume"));

            weak.close();

            assertEquals(60.0, mpv.getPropertyDouble("volume"), "core must stay alive after weak client is closed");
        } finally {
            mpv.close();
        }
    }

    @Test
    void renderContextExtras() throws InterruptedException {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, mpv.initialize());
            MpvRenderContext rc = MpvRenderContext.createSoftware(mpv);

            java.util.concurrent.atomic.AtomicInteger updates = new java.util.concurrent.atomic.AtomicInteger();
            rc.setUpdateCallback(updates::incrementAndGet);
            long deadline = System.nanoTime() + 3_000_000_000L;
            while (updates.get() == 0 && System.nanoTime() < deadline) {
                Thread.sleep(50);
            }
            assertTrue(updates.get() > 0, "update callback was never invoked");

            MpvFrameInfo info = rc.getFrameInfo();
            if (info != null) {
                assertTrue(info.targetTime() >= 0);
            }

            assertTrue(rc.setIccProfile(new byte[16]) != SUCCESS, "ICC profile on sw backend must be rejected");

            rc.reportSwap();
            rc.setFlipY(true);
            rc.setUpdateCallback(null);

            rc.close();
        } finally {
            mpv.close();
        }
    }

    @Test
    void softwareRenderWrongArgs() {
        Mpv mpv = Mpv.create();
        try {
            assertEquals(SUCCESS, mpv.initialize());
            MpvRenderContext rc = MpvRenderContext.createSoftware(mpv);

            ByteBuffer heap = ByteBuffer.allocate(64 * 64 * 4);
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                    () -> rc.renderToBuffer(heap, 64, 64, 256, "rgb0"));

            rc.close();
        } finally {
            mpv.close();
        }
    }
}
