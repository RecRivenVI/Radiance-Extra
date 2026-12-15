package com.radiance.extra.compatibility.simulated;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radiance.api.render.DrawLayers;
import com.radiance.render.contract.RenderAbi;
import com.radiance.render.contract.SurfaceMaterial;
import net.minecraft.client.renderer.RenderType;

/** Converts Simulated's spring vertex contract into Radiance material data. */
public final class SimulatedVertexCompatibility {
    // A lock is a transient textured cutout. It never participates in local-model reuse.
    private static final SurfaceMaterial.MaterialPolicy LOCK =
            new SurfaceMaterial.MaterialPolicy(
                    RenderAbi.ALPHA_CUTOUT_LOW,
                    SurfaceMaterial.ColorSemantics.MULTIPLY,
                    false,
                    true,
                    true,
                    SurfaceMaterial.NormalSemantics.GEOMETRIC_BRDF);

    private SimulatedVertexCompatibility() {}

    public static VertexConsumer createQuadConsumer(
            ByteBufferBuilder allocator, RenderType renderType) {
        if (isLockLayer(renderType))
            return DrawLayers.physicalQuads(allocator, renderType, LOCK, 1);
        var spring = SpringDrawContract.from(renderType);
        return spring == null ? null : SpringWorldLowering.createConsumer(allocator, spring);
    }

    public static boolean isLockLayer(RenderType type) {
        return "simulated:lock".equals(type.name);
    }
}
