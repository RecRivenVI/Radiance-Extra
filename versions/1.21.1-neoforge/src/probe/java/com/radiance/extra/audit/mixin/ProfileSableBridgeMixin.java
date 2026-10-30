package com.radiance.extra.audit.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.radiance.audit.*;
import com.radiance.audit.FrameProfiler;
import com.radiance.audit.FrameTimings.Stage;
import com.radiance.extra.compatibility.sable.SableSubLevelBridge;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = SableSubLevelBridge.class, remap = false)
public abstract class ProfileSableBridgeMixin {
    @WrapMethod(method = "entityRenderTransform")
    private static SableSubLevelBridge.EntityRenderTransform audit$entity(
            net.minecraft.world.entity.Entity entity,
            float partial,
            double x,
            double y,
            double z,
            Operation<SableSubLevelBridge.EntityRenderTransform> original) {
        try (var stage = FrameProfiler.span(Stage.ENTITY_SOURCE_LOOKUP)) {
            return original.call(entity, partial, x, y, z);
        }
    }

    @WrapMethod(method = "update")
    private static void audit$update(
            ClientLevel level, Camera camera, float partialTick, Operation<Void> original) {
        try (var ignored = FrameProfiler.span(Stage.SABLE_UPDATE)) {
            original.call(level, camera, partialTick);
        }
    }

    @WrapMethod(method = "queueSingleBlocks")
    private static void audit$single(
            ClientLevel level, float partialTick, Operation<Void> original) {
        try (var ignored = FrameProfiler.span(Stage.SABLE_SINGLE_BLOCKS)) {
            original.call(level, partialTick);
        }
    }

    @WrapMethod(method = "queueBlockEntitiesWithCrumbling")
    private static void audit$blockEntities(
            ClientLevel level,
            Camera camera,
            BlockEntityRenderDispatcher dispatcher,
            it.unimi.dsi.fastutil.longs.Long2ObjectMap<
                            java.util.SortedSet<
                                    net.minecraft.server.level.BlockDestructionProgress>>
                    breakingProgressions,
            float partialTick,
            Operation<Void> original) {
        try (var ignored = FrameProfiler.span(Stage.SABLE_BLOCK_ENTITIES)) {
            original.call(level, camera, dispatcher, breakingProgressions, partialTick);
        }
    }
}
