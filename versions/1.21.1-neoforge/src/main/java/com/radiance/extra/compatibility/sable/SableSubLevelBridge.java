package com.radiance.extra.compatibility.sable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radiance.client.proxy.world.ChunkProxy;
import com.radiance.client.proxy.world.EntityProxy;
import com.radiance.client.vertex.StorageVertexConsumerProvider;
import com.radiance.extra.compatibility.veil.VeilAdapter;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinhelpers.block_outline_render.SubLevelCamera;
import dev.ryanhcode.sable.mixinterface.BlockEntityRenderDispatcherExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;

/** 将 Sable 的隔离区块接入 Radiance/Radiance native，而不是让它们回落到不可用的 OpenGL {@code VertexBuffer} 路径。 */
public final class SableSubLevelBridge {

    private static final String VANILLA_RENDER_DATA =
            "dev.ryanhcode.sable.sublevel.render.vanilla.VanillaChunkedSubLevelRenderData";
    private static final String VANILLA_SINGLE_RENDER_DATA =
            "dev.ryanhcode.sable.sublevel.render.vanilla.VanillaSingleSubLevelRenderData";

    private SableSubLevelBridge() {}

    /** Restores the Sable setup hook skipped by Radiance's shortened terrain setup. */
    public static void prepareRenderer(
            ClientLevel level,
            Camera camera,
            net.minecraft.client.renderer.culling.Frustum frustum,
            boolean spectator) {
        if (net.neoforged.fml.ModList.get().isLoaded("sable")) {
            RendererLifecycle.prepare(level, camera, frustum, spectator);
        }
    }

    // Keep optional Sable/Veil types out of the always-loaded bridge's signatures.
    private static final class RendererLifecycle {
        private static void prepare(
                ClientLevel level,
                Camera camera,
                net.minecraft.client.renderer.culling.Frustum frustum,
                boolean spectator) {
            var container = dev.ryanhcode.sable.api.sublevel.SubLevelContainer.getContainer(level);
            if (container == null) return;
            var dispatcher =
                    dev.ryanhcode.sable.sublevel.render.dispatcher.SubLevelRenderDispatcher.get();
            dispatcher.preRenderChunks(camera);
            Vec3 position = camera.getPosition();
            dispatcher.updateCulling(
                    container.getAllSubLevels(),
                    position.x,
                    position.y,
                    position.z,
                    VeilAdapter.createRenderBridge(frustum),
                    spectator);
        }
    }

    public static void update(ClientLevel level, Camera camera, float partialTick) {
        if (net.neoforged.fml.ModList.get().isLoaded("sable"))
            SableSceneRegistry.update(level, partialTick);
    }

    /** Source-owned local models share definitions and only update their parent-space pose. */
    public static void queueSingleBlocks(ClientLevel level, float partialTick) {
        if (net.neoforged.fml.ModList.get().isLoaded("sable")) SableSceneRegistry.drawSingles();
    }

    public static void markDirty(SectionRenderDispatcher.RenderSection section) {
        ChunkProxy.enqueueExternalRebuild(section);
    }

    /**
     * Resolves the selected plot block back to its sublevel and supplies both the camera-relative
     * event transform used by NeoForge highlights and the local transform used by Radiance's own
     * outline mesh.
     */
    public static BlockOutlineContext blockOutlineContext(
            ClientLevel level, Camera camera, BlockPos blockPos, float partialTick) {
        Object subLevel = blockSubLevel(level, blockPos);
        if (subLevel == null) {
            return null;
        }

        Object pose = ((ClientSubLevel) subLevel).renderPose(partialTick);
        var member = SableSceneRegistry.entry(subLevel);
        PoseComponents components =
                member != null && member.pose != null ? member.pose : readPose(pose);
        if (components == null) {
            return null;
        }

        Vec3 localCamera = localCameraPosition(camera.getPosition(), components);
        Camera eventCamera = createBlockOutlineCamera(camera, pose);
        return new BlockOutlineContext(
                eventCamera,
                new Quaternionf(components.orientation),
                new Vector3d(components.scale),
                new Vector3d(components.rotationPoint),
                new Vector3d(components.position),
                localCamera,
                eventCamera != camera);
    }

    public static void finishBlockOutlineContext(BlockOutlineContext context) {
        if (context == null || !context.adaptedCamera) {
            return;
        }
        OutlineCamera.clear();
    }

    /**
     * Draws Sable's F3+B sub-level debug boxes. Sable renders these inside {@code
     * LevelRenderer.renderLevel} TAIL, which Radiance replaces wholesale, so the bridge re-emits
     * the same camera-relative line boxes through the world debug-line path.
     */
    public static void queueDebugBoxes(ClientLevel level, Camera camera, float partialTick) {
        Collection<?> subLevels = getSubLevels(level);
        if (subLevels == null || subLevels.isEmpty()) {
            return;
        }
        PoseStack pose = new PoseStack();
        Vec3 cameraPosition = camera.getPosition();
        // The grey bound box is axis-aligned in camera-relative world: it only follows the
        // sub-level position, so it keeps the world-origin line frame.
        StorageVertexConsumerProvider axisStorage = new StorageVertexConsumerProvider(4096, 1.0F);
        try {
            for (Object subLevel : subLevels) {
                var source = (ClientSubLevel) subLevel;
                var bounds = source.boundingBox();
                if (bounds == null) {
                    continue;
                }
                LevelRenderer.renderLineBox(
                        pose,
                        axisStorage.getBuffer(RenderType.lines()),
                        bounds.minX() - cameraPosition.x,
                        bounds.minY() - cameraPosition.y,
                        bounds.minZ() - cameraPosition.z,
                        bounds.maxX() - cameraPosition.x,
                        bounds.maxY() - cameraPosition.y,
                        bounds.maxZ() - cameraPosition.z,
                        0.5F,
                        0.5F,
                        0.5F,
                        0.7F);

                var plot = source.getPlot();
                var plotBounds = plot == null ? null : plot.getBoundingBox();
                PoseComponents renderPose = readPose(source.renderPose(partialTick));
                if (plotBounds == null || renderPose == null) {
                    continue;
                }

                // The plot box and rotation marker are drawn in the sub-level's own frame, so they
                // carry its full orientation.
                StorageVertexConsumerProvider posedStorage =
                        new StorageVertexConsumerProvider(4096, 1.0F);
                VertexConsumer consumer = posedStorage.getBuffer(RenderType.lines());
                Quaternionf orientation = new Quaternionf(renderPose.orientation);
                pose.pushPose();
                try {
                    pose.translate(
                            renderPose.position.x - cameraPosition.x,
                            renderPose.position.y - cameraPosition.y,
                            renderPose.position.z - cameraPosition.z);
                    pose.mulPose(orientation);
                    LevelRenderer.renderLineBox(
                            pose,
                            consumer,
                            plotBounds.minX() - renderPose.rotationPoint.x,
                            plotBounds.minY() - renderPose.rotationPoint.y,
                            plotBounds.minZ() - renderPose.rotationPoint.z,
                            plotBounds.maxX() + 1.0 - renderPose.rotationPoint.x,
                            plotBounds.maxY() + 1.0 - renderPose.rotationPoint.y,
                            plotBounds.maxZ() + 1.0 - renderPose.rotationPoint.z,
                            0.9F,
                            0.5F,
                            0.5F,
                            1.0F);
                    LevelRenderer.renderLineBox(
                            pose,
                            consumer,
                            -2.0F / 16.0F,
                            -2.0F / 16.0F,
                            -2.0F / 16.0F,
                            2.0F / 16.0F,
                            2.0F / 16.0F,
                            2.0F / 16.0F,
                            0.7F,
                            0.7F,
                            0.5F,
                            1.0F);
                } finally {
                    pose.popPose();
                }

                EntityProxy.queueDefaultWorldDebugLines(
                        posedStorage,
                        0.0,
                        0.0,
                        0.0,
                        "sable_sublevel",
                        com.radiance.client.constant.Constants.Coordinates.CAMERA_SHIFT,
                        EntityProxy.lineFrameFromOrientation(orientation));
            }
        } catch (RuntimeException | Error failure) {
            axisStorage.close();
            throw failure;
        }
        EntityProxy.queueDefaultWorldDebugLines(
                axisStorage,
                0.0,
                0.0,
                0.0,
                "sable_sublevel",
                com.radiance.client.constant.Constants.Coordinates.CAMERA_SHIFT,
                null);
    }

    /**
     * Radiance 直接调用 {@link net.minecraft.client.renderer.entity.EntityRenderDispatcher}， 会绕过 Sable
     * 注入在 {@code LevelRenderer.renderEntity} 上的位姿变换。这里复现该变换， 让实体网格仍以自身原点捕获，而由 Radiance 把原点放到
     * sublevel 的渲染位置。
     */
    public static EntityRenderTransform entityRenderTransform(
            Entity entity,
            float partialTick,
            double interpolatedX,
            double interpolatedY,
            double interpolatedZ) {
        Object contained = entitySubLevel(entity, false);
        if (contained != null) {
            PoseComponents renderPose = renderPose(contained, partialTick);
            if (renderPose == null) {
                return null;
            }

            Vector3d worldPosition =
                    transformPosition(
                            new Vector3d(interpolatedX, interpolatedY, interpolatedZ), renderPose);
            var member = SableSceneRegistry.entry(contained);
            return new EntityRenderTransform(
                    worldPosition,
                    new Quaternionf(renderPose.orientation),
                    true,
                    member == null
                            ? null
                            : member.space.placement(
                                    new Vector3d(interpolatedX, interpolatedY, interpolatedZ)
                                            .sub(member.origin),
                                    member.basis));
        }

        Object tracking = entitySubLevel(entity, true);
        if (tracking == null || entity.isPassenger()) {
            return null;
        }

        var tracked = (SubLevel) tracking;
        PoseComponents lastPose = readPose(tracked.lastPose());
        PoseComponents logicalPose = readPose(tracked.logicalPose());
        PoseComponents renderPose = renderPose(tracking, partialTick);
        if (lastPose == null || logicalPose == null || renderPose == null) {
            return null;
        }

        Vector3d previousLocal =
                inverseTransformPosition(
                        new Vector3d(entity.xOld, entity.yOld, entity.zOld), lastPose);
        Vector3d currentLocal =
                inverseTransformPosition(
                        new Vector3d(entity.getX(), entity.getY(), entity.getZ()), logicalPose);
        Vector3d interpolatedLocal =
                new Vector3d(
                        Mth.lerp(partialTick, previousLocal.x, currentLocal.x),
                        Mth.lerp(partialTick, previousLocal.y, currentLocal.y),
                        Mth.lerp(partialTick, previousLocal.z, currentLocal.z));
        return new EntityRenderTransform(
                transformPosition(interpolatedLocal, renderPose), new Quaternionf(), false, null);
    }

    public static void queueBlockEntities(
            ClientLevel level,
            Camera camera,
            BlockEntityRenderDispatcher dispatcher,
            float partialTick) {
        queueBlockEntitiesWithCrumbling(level, camera, dispatcher, null, partialTick);
    }

    public static void queueBlockEntitiesWithCrumbling(
            ClientLevel level,
            Camera camera,
            BlockEntityRenderDispatcher dispatcher,
            it.unimi.dsi.fastutil.longs.Long2ObjectMap<
                            java.util.SortedSet<
                                    net.minecraft.server.level.BlockDestructionProgress>>
                    breakingProgressions,
            float partialTick) {
        Collection<?> subLevels = getSubLevels(level);
        if (subLevels == null || subLevels.isEmpty()) {
            return;
        }

        try {
            for (Object subLevel : subLevels) {
                Object renderData = ((ClientSubLevel) subLevel).getRenderData();
                if (!isSupportedRenderData(renderData)) {
                    continue;
                }

                PoseComponents components = renderPose(subLevel, partialTick);
                if (components == null) {
                    continue;
                }

                var member = SableSceneRegistry.entry(subLevel);
                Collection<BlockEntity> blockEntities =
                        member == null ? List.of() : member.blockEntities;
                if (blockEntities.isEmpty()) {
                    continue;
                }

                setBlockEntityCamera(
                        dispatcher, localCameraPosition(camera.getPosition(), components));
                EntityProxy.queueSpatialBlockEntities(
                        blockEntities,
                        dispatcher,
                        partialTick,
                        member.space,
                        member.origin,
                        System.identityHashCode(subLevel),
                        com.radiance.extra.integration.ExtraLineSources.SABLE,
                        breakingProgressions);
            }
        } finally {
            setBlockEntityCamera(dispatcher, null);
        }
    }

    public static com.radiance.api.render.SourceIntegration.BlockTransform blockTransform(
            ClientLevel level, BlockPos blockPos, float partialTick) {
        if (level == null || blockPos == null) return null;
        Object subLevel = blockSubLevel(level, blockPos);
        if (!(subLevel instanceof ClientSubLevel)) return null;
        var member = SableSceneRegistry.entry(subLevel);
        if (member != null && member.initialized) {
            return computeBlockTransform(
                    member.space.transform(new org.joml.Matrix4d()),
                    member.origin,
                    blockPos,
                    member.space);
        }
        PoseComponents components = renderPose(subLevel, partialTick);
        if (components == null) return null;
        var localTransform =
                new org.joml.Matrix4f()
                        .rotate(new Quaternionf(components.orientation))
                        .scale(
                                (float) components.scale.x,
                                (float) components.scale.y,
                                (float) components.scale.z);
        var rotationPoint = new Vector3d(components.rotationPoint);
        var worldPosition = new Vector3d(components.position);
        var worldBlockCenter =
                transformPosition(
                        new Vector3d(
                                blockPos.getX() + 0.5,
                                blockPos.getY() + 0.5,
                                blockPos.getZ() + 0.5),
                        components);
        return new com.radiance.api.render.SourceIntegration.BlockTransform(
                localTransform, rotationPoint, worldPosition, worldBlockCenter, null);
    }

    static com.radiance.api.render.SourceIntegration.BlockTransform computeBlockTransform(
            org.joml.Matrix4d pose,
            org.joml.Vector3dc origin,
            BlockPos blockPos,
            com.radiance.api.render.RenderSpace space) {
        var linear = new org.joml.Matrix3f(new org.joml.Matrix4f(pose));
        var localTransform = new org.joml.Matrix4f(linear);
        var rotationPoint = new Vector3d(origin);
        var worldPosition = pose.getTranslation(new Vector3d());
        var worldBlockCenter =
                pose.transformPosition(
                        new Vector3d(
                                blockPos.getX() + 0.5 - origin.x(),
                                blockPos.getY() + 0.5 - origin.y(),
                                blockPos.getZ() + 0.5 - origin.z()));
        var placement = space == null ? null : space.placement(new Vector3d(), linear);
        return new com.radiance.api.render.SourceIntegration.BlockTransform(
                localTransform, rotationPoint, worldPosition, worldBlockCenter, placement);
    }

    private static Collection<?> getSubLevels(ClientLevel level) {
        return net.neoforged.fml.ModList.get().isLoaded("sable")
                ? SableSceneRegistry.members(level)
                : null;
    }

    private static PoseComponents renderPose(Object source, float partialTick) {
        var member = SableSceneRegistry.entry(source);
        return member != null && member.pose != null
                ? member.pose
                : readPose(((ClientSubLevel) source).renderPose(partialTick));
    }

    private static Object entitySubLevel(Entity entity, boolean tracking) {
        if (!net.neoforged.fml.ModList.get().isLoaded("sable")) return null;
        return tracking
                ? dev.ryanhcode.sable.Sable.HELPER.getTrackingSubLevel(entity)
                : dev.ryanhcode.sable.Sable.HELPER.getContaining(entity);
    }

    public static Object blockSource(net.minecraft.world.level.block.entity.BlockEntity entity) {
        return entity.getLevel() instanceof ClientLevel client
                ? blockSubLevel(client, entity.getBlockPos())
                : null;
    }

    private static Object blockSubLevel(ClientLevel level, BlockPos blockPos) {
        if (!net.neoforged.fml.ModList.get().isLoaded("sable")) return null;
        return dev.ryanhcode.sable.Sable.HELPER.getContaining(level, blockPos);
    }

    private static boolean isSupportedRenderData(Object renderData) {
        return isChunkedRenderData(renderData) || isSingleRenderData(renderData);
    }

    private static boolean isChunkedRenderData(Object renderData) {
        return renderData != null && VANILLA_RENDER_DATA.equals(renderData.getClass().getName());
    }

    private static boolean isSingleRenderData(Object renderData) {
        return renderData != null
                && VANILLA_SINGLE_RENDER_DATA.equals(renderData.getClass().getName());
    }

    private static Camera createBlockOutlineCamera(Camera camera, Object pose) {
        return OutlineCamera.adapt(camera, pose);
    }

    // Defining the optional camera subtype on the outer class breaks verification without Sable.
    private static final class OutlineCamera {
        private static final SubLevelCamera camera = new SubLevelCamera();

        private static Camera adapt(Camera delegate, Object pose) {
            camera.setCamera(delegate);
            camera.setPose((Pose3dc) pose);
            return camera;
        }

        private static void clear() {
            camera.clear();
        }
    }

    private static PoseComponents readPose(Object pose) {
        if (pose == null) return null;
        if (!(pose instanceof Pose3dc value))
            throw new IllegalArgumentException(
                    "Unsupported Sable pose type: " + pose.getClass().getName());
        return new PoseComponents(
                new Vector3d(value.position()),
                new Quaterniond(value.orientation()).normalize(),
                new Vector3d(value.rotationPoint()),
                new Vector3d(value.scale()));
    }

    private static Vector3d transformPosition(Vector3d position, PoseComponents pose) {
        // Analytic form of Pose3dc#transformPosition. Matrix4d#invert() is not used anywhere here:
        // at plot-scale translations (~2e7) JOML's fast inverse path is inaccurate and corrupted
        // the sub-level entity placement by multiple blocks.
        Vector3d local = position.sub(pose.rotationPoint, position).mul(pose.scale);
        pose.orientation.transform(local, local);
        return local.add(pose.position);
    }

    private static Vector3d inverseTransformPosition(Vector3d position, PoseComponents pose) {
        Vector3d local = position.sub(pose.position, position);
        pose.orientation.transformInverse(local, local);
        local.mul(1.0 / pose.scale.x, 1.0 / pose.scale.y, 1.0 / pose.scale.z);
        return local.add(pose.rotationPoint);
    }

    private static Vec3 localCameraPosition(Vec3 cameraPosition, PoseComponents pose) {
        Vector3d local =
                new Vector3d(cameraPosition.x, cameraPosition.y, cameraPosition.z)
                        .sub(pose.position);
        pose.orientation.transformInverse(local, local);
        local.mul(1.0 / pose.scale.x, 1.0 / pose.scale.y, 1.0 / pose.scale.z)
                .add(pose.rotationPoint);
        return new Vec3(local.x, local.y, local.z);
    }

    private static void setBlockEntityCamera(
            BlockEntityRenderDispatcher dispatcher, Vec3 position) {
        if (!(dispatcher instanceof BlockEntityRenderDispatcherExtension camera))
            throw new IllegalStateException(
                    "Installed Sable block entity camera extension is missing");
        camera.sable$setCameraPosition(position);
    }

    record PoseComponents(
            Vector3d position, Quaterniond orientation, Vector3d rotationPoint, Vector3d scale) {}

    /**
     * @param position world-space position of the rendered geometry origin
     * @param orientation model rotation applied by the host renderer (body pose)
     * @param rotatesModel whether the caller must apply {@code orientation} to the body and to the
     *     captured line frame. Tracking entities are only repositioned by the host, so their lines
     *     keep the world-origin frame.
     */
    public record EntityRenderTransform(
            Vector3d position,
            Quaternionf orientation,
            boolean rotatesModel,
            com.radiance.api.render.RenderSpace.Placement placement) {}

    public record BlockOutlineContext(
            Camera camera,
            Quaternionf orientation,
            Vector3d scale,
            Vector3d rotationPoint,
            Vector3d worldPosition,
            Vec3 localCameraPosition,
            boolean adaptedCamera)
            implements com.radiance.api.render.SourceIntegration.Outline {

        @Override
        public void close() {
            finishBlockOutlineContext(this);
        }

        public void applyEventTransform(PoseStack poseStack, Vec3 realCameraPosition) {
            poseStack.translate(
                    worldPosition.x - realCameraPosition.x,
                    worldPosition.y - realCameraPosition.y,
                    worldPosition.z - realCameraPosition.z);
            poseStack.mulPose(orientation);
            poseStack.translate(
                    localCameraPosition.x - rotationPoint.x,
                    localCameraPosition.y - rotationPoint.y,
                    localCameraPosition.z - rotationPoint.z);
            poseStack.scale((float) scale.x, (float) scale.y, (float) scale.z);
        }

        public void applyLocalTransform(PoseStack poseStack, BlockPos blockPos) {
            poseStack.mulPose(orientation);
            poseStack.scale((float) scale.x, (float) scale.y, (float) scale.z);
            poseStack.translate(
                    blockPos.getX() - rotationPoint.x,
                    blockPos.getY() - rotationPoint.y,
                    blockPos.getZ() - rotationPoint.z);
        }
    }
}
