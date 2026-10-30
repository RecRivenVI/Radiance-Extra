package com.radiance.extra.mixins.compatibility.sable;

import com.radiance.api.render.WorldScene;
import com.radiance.extra.compatibility.sable.SableSceneRegistry;
import com.radiance.extra.render.WorldSourceCapabilities;
import dev.ryanhcode.sable.render.water_occlusion.WaterOcclusionRenderer;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WaterOcclusionRenderer.class, remap = false)
public abstract class SableWaterOcclusionMixins {
    @Shadow
    private void updateFramebuffers(boolean needed) {
        throw new AssertionError();
    }

    @Inject(method = "preRenderTranslucent", at = @At("HEAD"), cancellable = true)
    private void radiance$useVolumeRayPolicy(Matrix4f view, Matrix4f projection, CallbackInfo ci) {
        var level = Minecraft.getInstance().level;
        if (level == null
                || !WorldSourceCapabilities.waterVolumes()
                || !WorldScene.capturingDefaultWorld(level)
                || !SableSceneRegistry.hasNativeWaterVolumes(level)) return;
        updateFramebuffers(false);
        ci.cancel();
    }
}
