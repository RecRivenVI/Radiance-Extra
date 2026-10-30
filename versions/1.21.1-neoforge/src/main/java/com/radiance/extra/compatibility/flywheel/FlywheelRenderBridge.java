package com.radiance.extra.compatibility.flywheel;

import com.radiance.api.render.SourceIntegration;
import dev.engine_room.flywheel.api.backend.RenderContext;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.impl.event.RenderContextImpl;
import dev.engine_room.flywheel.lib.visualization.VisualizationHelper;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.SortedSet;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** Restores the dispatcher calls in the replaced LevelRenderer. */
public final class FlywheelRenderBridge {
    private FlywheelRenderBridge() {}

    public static Frame begin(
            LevelRenderer renderer,
            ClientLevel level,
            RenderBuffers buffers,
            Matrix4fc modelView,
            Matrix4f projection,
            Camera camera,
            DeltaTracker deltaTracker) {
        return Installation.PRESENT
                ? Linked.begin(
                        renderer, level, buffers, modelView, projection, camera, deltaTracker)
                : Frame.EMPTY;
    }

    public static boolean shouldSkipVanillaEntity(ClientLevel level, Entity entity) {
        return Installation.PRESENT && Linked.ownsEntity(level, entity);
    }

    /** Uses Flywheel's decision because a visualizer may retain vanilla-rendered parts. */
    public static boolean shouldSkipVanillaBlockEntity(ClientLevel level, BlockEntity blockEntity) {
        return Installation.PRESENT && Linked.ownsBlockEntity(level, blockEntity);
    }

    private static final class Installation {
        private static final boolean PRESENT = ModList.get().isLoaded("flywheel");
    }

    public static final class Frame implements SourceIntegration.Frame {
        private static final Frame EMPTY = new Frame(null, null);
        private final Object dispatcher;
        private final Object context;

        private Frame(Object dispatcher, Object context) {
            this.dispatcher = dispatcher;
            this.context = context;
        }

        @Override
        public void afterEntities() {
            if (active()) Linked.afterEntities(dispatcher, context);
        }

        @Override
        public void beforeCrumbling(Long2ObjectMap<SortedSet<BlockDestructionProgress>> progress) {
            if (active()) Linked.beforeCrumbling(dispatcher, context, progress);
        }

        @Override
        public boolean active() {
            return dispatcher != null;
        }
    }

    // The outer bridge also loads on installations without Flywheel.
    private static final class Linked {
        private static Frame begin(
                LevelRenderer renderer,
                ClientLevel level,
                RenderBuffers buffers,
                Matrix4fc modelView,
                Matrix4f projection,
                Camera camera,
                DeltaTracker deltaTracker) {
            var manager = VisualizationManager.get(level);
            if (manager == null) return Frame.EMPTY;
            var context =
                    RenderContextImpl.create(
                            renderer,
                            level,
                            buffers,
                            modelView,
                            projection,
                            camera,
                            deltaTracker.getGameTimeDeltaPartialTick(false));
            var dispatcher = manager.renderDispatcher();
            dispatcher.onStartLevelRender(context);
            return new Frame(dispatcher, context);
        }

        private static boolean ownsEntity(ClientLevel level, Entity entity) {
            return VisualizationManager.get(level) != null
                    && VisualizationHelper.skipVanillaRender(entity);
        }

        private static boolean ownsBlockEntity(ClientLevel level, BlockEntity entity) {
            return VisualizationManager.get(level) != null
                    && VisualizationHelper.skipVanillaRender(entity);
        }

        private static void afterEntities(Object dispatcher, Object context) {
            ((VisualizationManager.RenderDispatcher) dispatcher)
                    .afterEntities((RenderContext) context);
        }

        private static void beforeCrumbling(
                Object dispatcher,
                Object context,
                Long2ObjectMap<SortedSet<BlockDestructionProgress>> progress) {
            ((VisualizationManager.RenderDispatcher) dispatcher)
                    .beforeCrumbling((RenderContext) context, progress);
        }
    }
}
