package com.radiance.extra.compatibility.sable;

import com.radiance.api.render.SectionHandoff;
import com.radiance.extra.compatibility.flywheel.FlywheelHandoffs;
import java.util.Collection;
import java.util.function.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Terrain, instanced visuals and ordinary BERs all publish through the same source operation. */
final class SableRenderPublications {
    private SableRenderPublications() {}

    static void transfer(
            SectionHandoff handoff,
            Level level,
            Object from,
            Object to,
            Function<BlockPos, BlockPos> mapping,
            Collection<BlockPos> destination,
            Function<BlockPos, BlockEntity> lookup) {
        handoff.participant(
                FlywheelHandoffs.transfer(level, from, to, mapping, destination, lookup));
        handoff.participant(
                SectionHandoff.transferBlockEntities(
                        level, from, to, mapping, destination, lookup));
    }

    static void retainSource(
            SectionHandoff handoff, Level level, Object source, BooleanSupplier ready) {
        handoff.participant(FlywheelHandoffs.retainSource(level, source, ready));
        handoff.participant(SectionHandoff.retainBlockEntities(level, source, ready));
    }
}
