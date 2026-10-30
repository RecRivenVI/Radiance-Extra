package com.radiance.extra.mixins.compatibility.sable;

import com.radiance.client.proxy.world.EntityProxy;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation.EntitySubLevelRotationHelper;
import java.util.function.Function;
import net.minecraft.world.entity.Entity;
import org.joml.Quaterniond;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents Sable's EntityRenderDispatcher hook from applying the sub-level orientation a second
 * time when EntityProxy already posed the entity's PoseStack while still allowing upright name
 * tags.
 */
@Pseudo
@Mixin(value = EntitySubLevelRotationHelper.class, remap = false)
public abstract class SableEntityRotationMixins {
    @Inject(method = "getEntityOrientation", at = @At("HEAD"), cancellable = true)
    private static void radiance$avoidDuplicateEntityRotation(
            Entity entity,
            Function<?, ?> poseGetter,
            float partialTick,
            EntitySubLevelRotationHelper.Type type,
            CallbackInfoReturnable<Quaterniond> cir) {
        if (type == EntitySubLevelRotationHelper.Type.ENTITY
                && EntityProxy.isSuppressingHostDispatcherRotation()) {
            cir.setReturnValue(null);
        }
    }
}
