package com.radiance.extra.mixin;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class ExtraMixinPlugin implements IMixinConfigPlugin {
    private static final boolean ENABLED = true;

    public void onLoad(String mixinPackage) {
        // Only renderBreakingTexture changes. Terrain still uses the live Block.shouldRenderFace.
        com.radiance.api.render.ReviewedTransformations.register(
                "aeronautics.neoforge.mixins.json:BlockRenderDispatcherMixin from mod aeronautics",
                "dev/eriksonn/aeronautics/neoforge/mixin/BlockRenderDispatcherMixin.class",
                "037c7b5119a22d791f68926ae9797652c2b40df1a93e78386bd43fb2fb2fb480");
        // The reviewed hook only prepares Flywheel's own MeshEmitter, never a PT consumer.
        com.radiance.api.render.ReviewedTransformations.register(
                "flywheel.impl.neoforge.mixins.json:ModelBlockRendererMixin from mod flywheel",
                "dev/engine_room/flywheel/impl/mixin/neoforge/ModelBlockRendererMixin.class",
                "a357bbd79cd3a12104c867b6e998240ae6ede2dfcfd7948fd84d1d2b185fbeb9");
        // The custom armor callback remains in actual.render().
        com.radiance.api.render.ReviewedTransformations.register(
                "create.mixins.json:client.HumanoidArmorLayerMixin from mod create",
                "com/simibubi/create/foundation/mixin/client/HumanoidArmorLayerMixin.class",
                "efafe2a10d40467764b89e4c1d3bc7f33e1cf7b8c843f17eb8b8a208c1b35caf");
        // The player pose adapter calls the original setModelProperties, including getArmPose.
        com.radiance.api.render.ReviewedTransformations.register(
                "create.mixins.json:client.PlayerRendererMixin from mod create",
                "com/simibubi/create/foundation/mixin/client/PlayerRendererMixin.class",
                "e5aa8110b5687835e5f700cb8a0abcd4c01e757a046faeab2dc8bfdb4de9f1c8");
        // The before/after skyhook callbacks still run in the original setupAnim on the direct
        // path. Create's armor layer classes retain their own rendering eligibility.
        com.radiance.api.render.ReviewedTransformations.register(
                "create.mixins.json:client.HumanoidModelMixin from mod create",
                "com/simibubi/create/foundation/mixin/client/HumanoidModelMixin.class",
                "6631b42ecd4d47d8d4b3b04e490d25426b2c7f34bfaea8e0a8e93e9d4de08e21");
        // Direct model capture still evaluates the actual setupAnim before extracting part poses.
        com.radiance.api.render.ReviewedTransformations.register(
                "simulated.mixins.json:handle.HumanoidModelMixin from mod simulated",
                "dev/simulated_team/simulated/mixin/handle/HumanoidModelMixin.class",
                "f7479d376258efde10d50ae46ed487ba7765273f27da76fd9a07d4524b0afe40");
        // Sable callbacks are retained or supplied at the same source-evaluation boundary.
        com.radiance.api.render.ReviewedTransformations.register(
                "sable.mixins.json:dynamic_directional_shading.ModelBlockRendererMixin from mod sable",
                "dev/ryanhcode/sable/mixin/dynamic_directional_shading/ModelBlockRendererMixin.class",
                "369c5ead2b3bf722d8c0efee7c04f9228fa92665d70407afbe7e3b704cf18a76");
        com.radiance.api.render.ReviewedTransformations.register(
                "sable.mixins.json:respawn_point.sleeping.LivingEntityRendererMixin from mod sable",
                "dev/ryanhcode/sable/mixin/respawn_point/sleeping/LivingEntityRendererMixin.class",
                "6b3f0069bdc3fd99e37ac830f46b997db2f854c75427b30c9070564ec1e78079");
        com.radiance.api.render.ReviewedTransformations.register(
                "sable.mixins.json:entity.entity_rotations_and_riding.EntityRendererMixin from mod sable",
                "dev/ryanhcode/sable/mixin/entity/entity_rotations_and_riding/EntityRendererMixin.class",
                "d725a31fa5e08e0b0f617b8ca449711e509c0b80f267010c303f229bf6639219");
        com.radiance.api.render.ReviewedTransformations.register(
                "sable.mixins.json:entity.entity_rendering.EntityRendererMixin from mod sable",
                "dev/ryanhcode/sable/mixin/entity/entity_rendering/EntityRendererMixin.class",
                "7d03882e881ebeeee06866ae4d50955b0a1cdd6a2039a2958fa0e02829421584");
        // These affect simulation and the original getLightColor called by the direct quad path.
        com.radiance.api.render.ReviewedTransformations.register(
                "sable.mixins.json:particle.ParticleMixin from mod sable",
                "dev/ryanhcode/sable/mixin/particle/ParticleMixin.class",
                "ee39995ca81387b36c93597661803ccb434889dc70c244a8e0be31d71c0feede");
        com.radiance.api.render.ReviewedTransformations.register(
                "sable.mixins.json:particle.FlameParticleMixin from mod sable",
                "dev/ryanhcode/sable/mixin/particle/FlameParticleMixin.class",
                "7d63996c79781db0548a89d73cb3a4c6a4c67b52550b7985ac940b6e642e2892");
        // Factory extensions remain append-only. VeilIntegration checks actual extra shards;
        // unknown additions still require complete state execution, never the declared-state path.
        com.radiance.api.render.ReviewedTransformations.register(
                "veil.neoforge.mixins.json:client.RenderTypeMixin from mod veil",
                "foundry/veil/forge/mixin/client/RenderTypeMixin.class",
                "15386f700cd82c51ef0517a3ddf21b9ed0cb09c43d36a4116f5207d81470a81d");
        com.radiance.api.render.ReviewedTransformations.register(
                "veil.rendertype.mixins.json:client.RenderTypeMixin from mod veil",
                "foundry/veil/mixin/rendertype/client/RenderTypeMixin.class",
                "68b1f4cc6e5dd5cf6b1cad7f6e8f5190b4c32989b352173d1176f3891deaa21d");
        com.radiance.api.render.ReviewedTransformations.register(
                "veil.rendertype.mixins.json:client.CompositeStateMixin from mod veil",
                "foundry/veil/mixin/rendertype/client/CompositeStateMixin.class",
                "554775b703209694cecdef6d54ddf95012b9ded389dda6c4b31fbef67b972116");
        // The LevelRenderer hook controls raster weather/particle targets. Radiance supplies
        // world weather and cloud geometry separately, with state checks on the actual layers.
        com.radiance.api.render.ReviewedTransformations.register(
                "veil.dynamicbuffer.mixins.json:client.DynamicBufferLevelRendererMixin from mod veil",
                "foundry/veil/mixin/dynamicbuffer/client/DynamicBufferLevelRendererMixin.class",
                "d407166fb48af9ef30f8566b3e848eee620c25f69ada24b5324751bae5c89990");
        // Both redirects remain active through the shared attachment's original renderLeash call.
        com.radiance.api.render.ReviewedTransformations.register(
                "sable.mixins.json:entity.entity_leashing.EntityRendererMixin from mod sable",
                "dev/ryanhcode/sable/mixin/entity/entity_leashing/EntityRendererMixin.class",
                "4e7f8e8887987f058f9b1d871447a686534da502a63f1ee78cea46f2d52615ce");
        if (com.radiance.extra.compatibility.voxy.VoxyPresence.PRESENT
                && ExtraFamilyPreflight.admitFamily("voxy", ExtraMixinPlugin.class.getClassLoader())
                                .status()
                        == com.radiance.render.contract.SourceAdmission.Status.ADMITTED)
            com.radiance.extra.compatibility.voxy.VoxyMixinBootstrap.register();
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return shouldApplyWithLoader(targetClassName, mixinClassName, getClass().getClassLoader());
    }

    static boolean shouldApplyWithLoader(
            String targetClassName, String mixinClassName, ClassLoader loader) {
        if (!ENABLED) return false;
        int compatibilityIndex = mixinClassName.indexOf(".compatibility.");
        if (compatibilityIndex < 0) return true;
        String family = mixinClassName.substring(compatibilityIndex + 15).split("\\.")[0];
        boolean useCache = loader == ExtraMixinPlugin.class.getClassLoader();
        if (!admitStatus(family, loader, useCache)) {
            return false;
        }
        if (mixinClassName.contains(".compatibility.voxy.")) {
            return admitStatus("voxy", loader, useCache);
        }
        if (mixinClassName.contains(".compatibility.simulated.SimulatedGroup")
                || mixinClassName.endsWith(".SimulatedSimpleSubLevelGroupMixins")) {
            return admitStatus("simulated", loader, useCache)
                    && admitStatus("simulated_group", loader, useCache)
                    && admitStatus("sable", loader, useCache)
                    && admitStatus("flywheel", loader, useCache);
        }
        if (mixinClassName.endsWith(".VeilWorldBlockLayersMixins")) {
            return admitStatus("veil", loader, useCache)
                    && admitStatus("veil_world_block_layers", loader, useCache);
        }
        if (mixinClassName.endsWith(".SableFlywheelEmbeddingMixins")) {
            return admitStatus("sable", loader, useCache)
                    && admitStatus("flywheel", loader, useCache)
                    && admitStatus("sable_flywheel", loader, useCache);
        }
        return true;
    }

    private static boolean admitStatus(String family, ClassLoader loader, boolean useCache) {
        if (!ExtraFamilyPreflight.hasExpectations(family)) {
            return false;
        }
        var verdict =
                useCache
                        ? ExtraFamilyPreflight.admitFamily(family, loader)
                        : ExtraFamilyPreflight.inspectWithLoader(family, loader);
        return verdict.status() == com.radiance.render.contract.SourceAdmission.Status.ADMITTED;
    }

    public void acceptTargets(Set<String> mine, Set<String> others) {}

    public List<String> getMixins() {
        return null;
    }

    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}

    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        com.radiance.extra.compatibility.veil.VeilMixinCompatibility.postApply(target, node);
    }

    public String getRefMapperConfig() {
        return null;
    }
}
