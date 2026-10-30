package com.radiance.extra.compatibility.sable;

import com.radiance.api.render.RenderSpace;
import com.radiance.extra.mixins.compatibility.sable.SableWaterVolumeAccessor;
import com.radiance.extra.render.WorldSourceCapabilities;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.render.water_occlusion.WaterOcclusionRenderer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionRegion;
import java.util.BitSet;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Vector3d;

/** Publishes Sable's occupancy; the retained space supplies the interpolated pose to all rays. */
final class SableWaterVolumes {
    private final Map<WaterOcclusionRegion, Published> published = new IdentityHashMap<>();
    private boolean ready;

    void update(ClientLevel level) {
        ready = false;
        if (!WorldSourceCapabilities.waterVolumes() || !WaterOcclusionRenderer.isEnabled()) {
            close();
            return;
        }
        var container = WaterOcclusionContainer.getContainer(level);
        if (container == null) {
            close();
            return;
        }
        var active = container.getRegions();
        boolean missingOwner = false;
        published
                .entrySet()
                .removeIf(
                        entry -> {
                            if (active.contains(entry.getKey())) return false;
                            entry.getValue().volume.close();
                            return true;
                        });
        for (var region : active) {
            var occupancy = region.getVolume();
            var minimum = occupancy.getMinBlockPos();
            var source = Sable.HELPER.getContaining(level, minimum);
            var shared =
                    source instanceof ClientSubLevel client
                            ? SableSceneRegistry.sharedSpace(client)
                            : null;
            var previous = published.get(region);
            if (source != null && shared == null) {
                missingOwner = true;
                if (previous != null) {
                    previous.volume.close();
                    published.remove(region);
                }
                continue;
            }
            RenderSpace owner = shared == null ? null : shared.space();
            BitSet occupied = ((SableWaterVolumeAccessor) occupancy).radiance$occupancy();
            if (previous != null && previous.owner == owner && previous.occupied.equals(occupied))
                continue;
            int width = occupancy.xSpan();
            int height = occupancy.ySpan();
            int depth = occupancy.zSpan();
            long cells = (long) width * height;
            if (width <= 0 || height <= 0 || depth <= 0 || cells > Integer.MAX_VALUE / depth)
                throw new IllegalArgumentException("Invalid Sable water occupancy dimensions");
            int[] words = new int[(int) ((cells * depth + 31) / 32)];
            var snapshot = (BitSet) occupied.clone();
            // BoundedBitVolume3i and WaterVolume both order cells by X, then Z, then Y.
            long[] packed = snapshot.toLongArray();
            for (int word = 0; word < Math.min(words.length, 2 * packed.length); word++)
                words[word] = (int) (packed[word >>> 1] >>> ((word & 1) * Integer.SIZE));
            var volume = previous == null ? new RenderSpace.WaterVolume() : previous.volume;
            var origin = new Vector3d(minimum.getX(), minimum.getY(), minimum.getZ());
            if (shared != null) origin.sub(shared.origin());
            volume.publish(owner, origin, width, height, depth, words);
            published.put(region, new Published(owner, volume, snapshot));
        }
        ready = !missingOwner;
    }

    boolean ready() {
        return ready;
    }

    void close() {
        for (var value : published.values()) value.volume.close();
        published.clear();
        ready = false;
    }

    private record Published(RenderSpace owner, RenderSpace.WaterVolume volume, BitSet occupied) {}
}
