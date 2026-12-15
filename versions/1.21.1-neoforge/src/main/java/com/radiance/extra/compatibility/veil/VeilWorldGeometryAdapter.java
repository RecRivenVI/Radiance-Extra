package com.radiance.extra.compatibility.veil;

import com.radiance.api.render.SectionMeshes;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;

/** Supplies Radiance-owned section geometry to Veil's extra world-layer draw. */
public final class VeilWorldGeometryAdapter {
    private VeilWorldGeometryAdapter() {}

    public static boolean translatedWorldLayer(net.minecraft.client.renderer.RenderType layer) {
        return com.radiance.api.render.WorldScene.capturingDefaultWorld()
                && com.radiance.extra.compatibility.aeronautics.LevititeLayers.owns(layer);
    }

    public static void withUploadedSections(
            ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections,
            double cameraX,
            double cameraY,
            double cameraZ,
            Runnable draw) {
        var uploaded = SectionMeshes.uploadedWorldSections();
        var previous = new ObjectArrayList<>(visibleSections);
        try {
            visibleSections.clear();
            visibleSections.addAll(uploaded);
            visibleSections.sort(
                    java.util.Comparator.comparingDouble(
                            section ->
                                    section.getBoundingBox()
                                            .getCenter()
                                            .distanceToSqr(cameraX, cameraY, cameraZ)));
            draw.run();
        } finally {
            visibleSections.clear();
            visibleSections.addAll(previous);
        }
    }
}
