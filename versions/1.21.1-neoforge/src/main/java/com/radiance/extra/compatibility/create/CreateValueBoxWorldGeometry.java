package com.radiance.extra.compatibility.create;

import com.radiance.api.render.WorldScene;
import com.radiance.api.render.WorldScene.Capture;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.renderer.MultiBufferSource;

/**
 * Captures every layer emitted while Create renders a ValueBox and submits it as world geometry.
 */
public final class CreateValueBoxWorldGeometry {

    private static final ThreadLocal<Deque<Capture>> CAPTURES =
            ThreadLocal.withInitial(ArrayDeque::new);

    private CreateValueBoxWorldGeometry() {}

    public static CaptureToken begin(Object owner) {
        Capture capture = WorldScene.capture(owner, "create/value_box", 0);
        CAPTURES.get().push(capture);
        return new CaptureToken(capture, Thread.currentThread());
    }

    public static MultiBufferSource route(MultiBufferSource original) {
        Capture capture = CAPTURES.get().peek();
        return capture == null ? original : capture.buffers()::getBuffer;
    }

    private static void finish(Capture expected, boolean commit) {
        Deque<Capture> captures = CAPTURES.get();
        if (captures.peek() != expected)
            throw new IllegalStateException(
                    "Create ValueBox world-geometry capture stack is unbalanced");
        captures.pop();
        if (captures.isEmpty()) CAPTURES.remove();
        if (commit) expected.submit();
        else expected.close();
    }

    public static final class CaptureToken implements AutoCloseable {
        private final Capture capture;
        private final Thread owner;
        private boolean committed;
        private boolean closed;

        private CaptureToken(Capture capture, Thread owner) {
            this.capture = capture;
            this.owner = owner;
        }

        public void commit() {
            requireOwner();
            if (closed) throw new IllegalStateException("Create ValueBox capture already closed");
            committed = true;
        }

        @Override
        public void close() {
            if (closed) return;
            requireOwner();
            finish(capture, committed);
            closed = true;
        }

        private void requireOwner() {
            if (Thread.currentThread() != owner) {
                throw new IllegalStateException(
                        "Create ValueBox capture closed from another thread");
            }
        }
    }
}
