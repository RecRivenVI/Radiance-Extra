package com.radiance.extra.mixins.compatibility.simulated;

import com.radiance.extra.compatibility.sable.SableSceneRegistry;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
        targets =
                "dev.simulated_team.simulated.content.blocks.swivel_bearing.SwivelBearingBlockEntity",
        remap = false)
public abstract class SimulatedSwivelHandoffMixins {
    @Shadow
    public abstract UUID getSubLevelID();

    @Shadow
    public abstract BlockPos getPlatePos();

    @Unique private UUID radiance$returnSource;
    @Unique private BlockPos radiance$returnPlate;

    @Inject(
            method = {"read", "tick"},
            at = @At("RETURN"))
    private void radiance$returnAnchor(CallbackInfo ci) {
        UUID source = getSubLevelID();
        BlockPos plate = getPlatePos();
        if ((source == null || plate == null)
                || (source.equals(radiance$returnSource) && plate.equals(radiance$returnPlate)))
            return;
        if (SableSceneRegistry.swivelReturn((BlockEntity) (Object) this, source, plate)) {
            radiance$returnSource = source;
            radiance$returnPlate = plate;
        }
    }
}
