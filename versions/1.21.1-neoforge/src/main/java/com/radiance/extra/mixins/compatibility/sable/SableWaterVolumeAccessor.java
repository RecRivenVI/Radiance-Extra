package com.radiance.extra.mixins.compatibility.sable;

import dev.ryanhcode.sable.util.BoundedBitVolume3i;
import java.util.BitSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = BoundedBitVolume3i.class, remap = false)
public interface SableWaterVolumeAccessor {
    @Accessor("bitSet")
    BitSet radiance$occupancy();
}
