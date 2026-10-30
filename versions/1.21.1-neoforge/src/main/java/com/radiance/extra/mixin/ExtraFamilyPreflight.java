package com.radiance.extra.mixin;

import com.radiance.api.render.BytecodePreflight;
import com.radiance.render.contract.SourceAdmission;
import com.radiance.render.contract.SourceAdmission.ClassExpectation;
import com.radiance.render.contract.SourceAdmission.FamilyKind;
import com.radiance.render.contract.SourceAdmission.FamilyVerdict;
import com.radiance.render.contract.SourceAdmission.MemberExpectation;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Zero-class-loading Stage 1 bytecode preflight expectations for every optional mod family hooked
 * by {@code radiance_extra}.
 */
public final class ExtraFamilyPreflight {
    private static final int MAX_CLASS_VERSION = 65; // Java 21 bytecode

    private static final Map<String, List<ClassExpectation>> EXPECTATIONS = buildExpectations();
    private static final Map<String, FamilyVerdict> CACHE = new LinkedHashMap<>();

    private ExtraFamilyPreflight() {}

    private static Map<String, List<ClassExpectation>> buildExpectations() {
        var map = new LinkedHashMap<String, List<ClassExpectation>>();
        map.put(
                "aeronautics",
                List.of(
                        new ClassExpectation(
                                "dev/eriksonn/aeronautics/content/blocks/levitite/LevititeShaderManager",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "getInstance",
                                                "(Ldev/ryanhcode/sable/sublevel/ClientSubLevel;)Ldev/eriksonn/aeronautics/content/blocks/levitite/LevititeShaderManager;"),
                                        new MemberExpectation("isEnabled", "()Z")),
                                List.of(
                                        new MemberExpectation(
                                                "managers", "Ljava/util/HashMap;")))));
        map.put(
                "flywheel",
                List.of(
                        new ClassExpectation(
                                "dev/engine_room/flywheel/impl/visualization/VisualizationManagerImpl",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(
                                        "dev/engine_room/flywheel/api/visualization/VisualizationManager"),
                                List.of(
                                        new MemberExpectation(
                                                "supportsVisualization",
                                                "(Lnet/minecraft/world/level/LevelAccessor;)Z"),
                                        new MemberExpectation(
                                                "beginFrame",
                                                "(Ldev/engine_room/flywheel/api/backend/RenderContext;)V"),
                                        new MemberExpectation(
                                                "renderCrumbling",
                                                "(Ldev/engine_room/flywheel/api/backend/RenderContext;Lit/unimi/dsi/fastutil/longs/Long2ObjectMap;)V")),
                                List.of()),
                        new ClassExpectation(
                                "dev/engine_room/flywheel/impl/BackendManagerImpl",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "currentBackend",
                                                "()Ldev/engine_room/flywheel/api/backend/Backend;"),
                                        new MemberExpectation("isBackendOn", "()Z")),
                                List.of()),
                        new ClassExpectation(
                                "dev/engine_room/flywheel/backend/compile/FlwProgramsReloader",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(
                                        "net/minecraft/server/packs/resources/ResourceManagerReloadListener"),
                                List.of(
                                        new MemberExpectation(
                                                "onResourceManagerReload",
                                                "(Lnet/minecraft/server/packs/resources/ResourceManager;)V")),
                                List.of())));
        map.put(
                "sable",
                List.of(
                        new ClassExpectation(
                                "dev/ryanhcode/sable/sublevel/ClientSubLevel",
                                MAX_CLASS_VERSION,
                                "dev/ryanhcode/sable/sublevel/SubLevel",
                                List.of("dev/ryanhcode/sable/companion/ClientSubLevelAccess"),
                                List.of(
                                        new MemberExpectation(
                                                "getRenderData",
                                                "()Ldev/ryanhcode/sable/sublevel/render/SubLevelRenderData;"),
                                        new MemberExpectation(
                                                "getLevel",
                                                "()Lnet/minecraft/client/multiplayer/ClientLevel;")),
                                List.of()),
                        new ClassExpectation(
                                "dev/ryanhcode/sable/render/water_occlusion/WaterOcclusionRenderer",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation("updateFramebuffers", "(Z)V"),
                                        new MemberExpectation(
                                                "preRenderTranslucent",
                                                "(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V")),
                                List.of()),
                        new ClassExpectation(
                                "dev/ryanhcode/sable/mixinhelpers/camera/camera_rotation/EntitySubLevelRotationHelper",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "getEntityOrientation",
                                                "(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Function;FLdev/ryanhcode/sable/mixinhelpers/camera/camera_rotation/EntitySubLevelRotationHelper$Type;)Lorg/joml/Quaterniond;")),
                                List.of())));
        map.put(
                "simulated",
                List.of(
                        new ClassExpectation(
                                "dev/simulated_team/simulated/content/blocks/spring/SpringRenderer",
                                MAX_CLASS_VERSION,
                                "com/simibubi/create/foundation/blockEntity/renderer/SmartBlockEntityRenderer",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "renderSafe",
                                                "(Ldev/simulated_team/simulated/content/blocks/spring/SpringBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V")),
                                List.of()),
                        new ClassExpectation(
                                "dev/simulated_team/simulated/content/end_sea/EndSeaShadowRenderer",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation("isEnabled", "()Z"),
                                        new MemberExpectation(
                                                "getShadowsFramebuffer",
                                                "()Lfoundry/veil/api/client/render/framebuffer/AdvancedFbo;")),
                                List.of())));
        map.put(
                "veil",
                List.of(
                        new ClassExpectation(
                                "foundry/veil/api/client/render/VeilRenderSystem",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation("drawScreenQuad", "()V"),
                                        new MemberExpectation(
                                                "drawInstanced",
                                                "(Lcom/mojang/blaze3d/vertex/VertexBuffer;I)V")),
                                List.of())));
        map.put(
                "create",
                List.of(
                        new ClassExpectation(
                                "com/simibubi/create/foundation/blockEntity/behaviour/ValueBox",
                                MAX_CLASS_VERSION,
                                "net/createmod/catnip/outliner/ChasingAABBOutline",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "render",
                                                "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/createmod/catnip/render/SuperRenderTypeBuffer;Lnet/minecraft/world/phys/Vec3;F)V"),
                                        new MemberExpectation(
                                                "renderContents",
                                                "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V")),
                                List.of()),
                        new ClassExpectation(
                                "com/simibubi/create/content/trains/track/TrackBlockOutline",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "drawCurveSelection",
                                                "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/phys/Vec3;)V"),
                                        new MemberExpectation(
                                                "drawCustomBlockSelection",
                                                "(Lnet/neoforged/neoforge/client/event/RenderHighlightEvent$Block;)V")),
                                List.of())));
        map.put(
                "catnip",
                List.of(
                        new ClassExpectation(
                                "net/createmod/catnip/outliner/Outliner",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "showAABB",
                                                "(Ljava/lang/Object;Lnet/minecraft/world/phys/AABB;)Lnet/createmod/catnip/outliner/Outline$OutlineParams;")),
                                List.of()),
                        new ClassExpectation(
                                "net/createmod/catnip/ghostblock/GhostBlocks",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "renderAll",
                                                "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/createmod/catnip/render/SuperRenderTypeBuffer;Lnet/minecraft/world/phys/Vec3;)V")),
                                List.of()),
                        new ClassExpectation(
                                "net/createmod/catnip/gui/UIRenderHelper",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "swapAndBlitColor",
                                                "(Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/blaze3d/pipeline/RenderTarget;)V")),
                                List.of()),
                        new ClassExpectation(
                                "net/createmod/catnip/render/ShadeSeparatingSuperByteBuffer",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "renderInto",
                                                "(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;)V")),
                                List.of()),
                        new ClassExpectation(
                                "net/createmod/catnip/gui/AbstractSimiScreen",
                                MAX_CLASS_VERSION,
                                "net/minecraft/client/gui/screens/Screen",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "renderWindow",
                                                "(Lnet/minecraft/client/gui/GuiGraphics;IIF)V")),
                                List.of())));
        map.put(
                "ponder",
                List.of(
                        new ClassExpectation(
                                "net/createmod/ponder/foundation/PonderScene",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "renderScene",
                                                "(Lnet/createmod/catnip/render/SuperRenderTypeBuffer;Lnet/minecraft/client/gui/GuiGraphics;F)V")),
                                List.of()),
                        new ClassExpectation(
                                "net/createmod/ponder/foundation/ui/PonderUI",
                                MAX_CLASS_VERSION,
                                "net/createmod/ponder/foundation/ui/AbstractPonderScreen",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "of",
                                                "(Lnet/minecraft/resources/ResourceLocation;)Lnet/createmod/ponder/foundation/ui/PonderUI;")),
                                List.of()),
                        new ClassExpectation(
                                "net/createmod/catnip/gui/UIRenderHelper",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "swapAndBlitColor",
                                                "(Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/blaze3d/pipeline/RenderTarget;)V")),
                                List.of())));
        map.put(
                "voxy",
                List.of(
                        new ClassExpectation(
                                "me/cortex/voxy/client/VoxyClient",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(new MemberExpectation("initVoxyClient", "()V")),
                                List.of()),
                        new ClassExpectation(
                                "me/cortex/voxy/client/core/VoxyRenderSystem",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "renderOpaque",
                                                "(Lme/cortex/voxy/client/core/rendering/Viewport;II)V")),
                                List.of())));
        // Companion cross-mod hooks
        map.put(
                "simulated_group",
                List.of(
                        new ClassExpectation(
                                "dev/simulated_team/simulated/util/SimpleSubLevelGroupRenderer",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "getRenderedChain",
                                                "(Ldev/ryanhcode/sable/sublevel/ClientSubLevel;)Ljava/util/Collection;"),
                                        new MemberExpectation(
                                                "renderGroup",
                                                "(Lnet/minecraft/client/multiplayer/ClientLevel;Ljava/util/Collection;Lfoundry/veil/api/client/render/framebuffer/AdvancedFbo;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Vector3d;Lorg/joml/Quaternionf;FZ)V")),
                                List.of())));
        map.put(
                "sable_flywheel",
                List.of(
                        new ClassExpectation(
                                "dev/ryanhcode/sable/neoforge/mixinterface/compatibility/flywheel/EmbeddedEnvironmentExtension",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "sable$setLightingInfo",
                                                "(Lorg/joml/Matrix4fc;IF)V")),
                                List.of())));
        map.put(
                "veil_world_block_layers",
                List.of(
                        new ClassExpectation(
                                "foundry/veil/ext/LevelRendererBlockLayerExtension",
                                MAX_CLASS_VERSION,
                                "java/lang/Object",
                                List.of(),
                                List.of(
                                        new MemberExpectation(
                                                "veil$drawBlockLayer",
                                                "(Lnet/minecraft/client/renderer/RenderType;DDDLorg/joml/Matrix4fc;Lorg/joml/Matrix4fc;)V")),
                                List.of())));
        return Map.copyOf(map);
    }

    public static List<String> allFamilies() {
        return List.copyOf(EXPECTATIONS.keySet());
    }

    public static List<String> optionalModIds() {
        return List.of(
                "sable",
                "flywheel",
                "simulated",
                "aeronautics",
                "veil",
                "voxy",
                "create",
                "ponder");
    }

    public static boolean hasExpectations(String family) {
        return family != null && EXPECTATIONS.containsKey(family);
    }

    public static synchronized FamilyVerdict admitFamily(String family, ClassLoader loader) {
        Objects.requireNonNull(family, "family");
        FamilyVerdict cached = CACHE.get(family);
        if (cached != null) {
            return cached;
        }
        FamilyVerdict verdict = inspectWithLoader(family, loader);
        CACHE.put(family, verdict);
        logVerdict(verdict);
        return verdict;
    }

    static FamilyVerdict inspectWithLoader(String family, ClassLoader loader) {
        List<ClassExpectation> expectations = EXPECTATIONS.get(family);
        if (expectations == null) {
            return new FamilyVerdict(
                    family,
                    FamilyKind.OPTIONAL_ADAPTER,
                    SourceAdmission.Stage.PRELOAD_PREFLIGHT,
                    SourceAdmission.Status.REJECTED_PREFLIGHT,
                    "Unknown optional compatibility family: " + family,
                    List.of("family:unknown"),
                    0L);
        }
        return BytecodePreflight.inspect(family, FamilyKind.OPTIONAL_ADAPTER, loader, expectations);
    }

    public static synchronized Optional<FamilyVerdict> verdict(String family) {
        return Optional.ofNullable(CACHE.get(family));
    }

    public static synchronized Map<String, FamilyVerdict> verdicts() {
        return Map.copyOf(CACHE);
    }

    private static void logVerdict(FamilyVerdict verdict) {
        var logger = com.mojang.logging.LogUtils.getLogger();
        if (verdict.status() == SourceAdmission.Status.REJECTED_PREFLIGHT) {
            logger.warn(
                    "TAKEOVER_PREFLIGHT family={} status={} reason={} evidence={}",
                    verdict.family(),
                    verdict.status(),
                    verdict.reason(),
                    verdict.evidence());
        } else {
            logger.info(
                    "TAKEOVER_PREFLIGHT family={} status={} reason={} evidence={}",
                    verdict.family(),
                    verdict.status(),
                    verdict.reason(),
                    verdict.evidence());
        }
    }
}
