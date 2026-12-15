package com.radiance.extra.compatibility.simulated;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radiance.api.render.DrawLayers;

/** Physical-surface lowering of the original live spring producer's vertices. */
public final class SpringWorldLowering {
    private SpringWorldLowering() {}

    public static VertexConsumer createConsumer(
            ByteBufferBuilder allocator, SpringDrawContract.Draw draw) {
        SpringShaderVerification.requireActive();
        // The source-owned spring template keeps local geometry; appearance and the
        // active RenderType still resolve the current stress tint, body image and sampler.
        return DrawLayers.physicalQuads(
                allocator, draw.renderType(), SpringDrawContract.WORLD_MATERIAL, 0);
    }
}
