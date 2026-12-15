package com.radiance.extra.compatibility.simulated;

import com.radiance.api.render.WorldScene;
import com.radiance.extra.compatibility.catnip.CatnipWorldGeometryCapture;
import net.createmod.catnip.render.SuperRenderTypeBuffer;

/** Captures the original staff producer, including its animated LineOutline geometry. */
public final class SimulatedStaffCapture implements AutoCloseable {
    private static final ThreadLocal<SimulatedStaffCapture> CURRENT = new ThreadLocal<>();
    private final SimulatedStaffCapture previous = CURRENT.get();
    private final WorldScene.Capture locks =
            WorldScene.capturePriority(
                    SimulatedStaffCapture.class, "radiance/physics_staff/locks", 1);

    public net.minecraft.client.renderer.MultiBufferSource.BufferSource lockBuffers() {
        return locks.buffers();
    }

    private final CatnipWorldGeometryCapture beams =
            new CatnipWorldGeometryCapture(
                    SimulatedStaffCapture.class, "radiance/outliner/physics_staff", 1.0F);

    public SimulatedStaffCapture() {
        CURRENT.set(this);
    }

    public static SuperRenderTypeBuffer beamBuffer(SuperRenderTypeBuffer original) {
        var scope = CURRENT.get();
        return scope == null ? original : scope.beams;
    }

    public void submit() {
        beams.submit();
        locks.submit();
    }

    @Override
    public void close() {
        if (previous == null) CURRENT.remove();
        else CURRENT.set(previous);
        try {
            beams.close();
        } finally {
            locks.close();
        }
    }
}
