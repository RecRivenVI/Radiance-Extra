package com.radiance.extra.compatibility.catnip;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radiance.api.render.WorldScene;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;

/** Captures Catnip's original cuboids and textured faces without rebuilding their geometry. */
public class CatnipWorldGeometryCapture implements SuperRenderTypeBuffer, AutoCloseable {
    private final WorldScene.Capture capture;

    public CatnipWorldGeometryCapture(Object owner, String contentPrefix, float emission) {
        capture = WorldScene.capture(owner, contentPrefix, emission);
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return capture.buffers().getBuffer(type);
    }

    @Override
    public VertexConsumer getEarlyBuffer(RenderType type) {
        return getBuffer(type);
    }

    @Override
    public VertexConsumer getLateBuffer(RenderType type) {
        return getBuffer(type);
    }

    @Override
    public void draw() {
        // Submission is deferred until the complete outline has been captured.
    }

    @Override
    public void draw(RenderType type) {
        // Keep all original layers together until submit().
    }

    public void submit() {
        capture.submit();
    }

    @Override
    public void close() {
        capture.close();
    }
}
