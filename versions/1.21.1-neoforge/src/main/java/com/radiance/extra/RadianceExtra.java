package com.radiance.extra;

import com.radiance.api.render.RenderPlatform;
import com.radiance.api.render.SourceIntegration;
import com.radiance.extra.mixin.ExtraFamilyPreflight;
import com.radiance.render.contract.SourceAdmission;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

@Mod(value = "radiance_extra", dist = Dist.CLIENT)
public final class RadianceExtra {
    public RadianceExtra() {
        var mods = ModList.get();
        ClassLoader loader = RadianceExtra.class.getClassLoader();
        admitAndRegister(
                mods::isLoaded,
                family ->
                        ExtraFamilyPreflight.verdict(family)
                                .orElseGet(() -> ExtraFamilyPreflight.admitFamily(family, loader)),
                RenderPlatform::recordAdmission,
                RadianceExtra::integrationsForFamily,
                integration -> RenderPlatform.register(RenderPlatform.API_VERSION, integration),
                RenderPlatform.resourceEpoch(),
                com.radiance.extra.compatibility.voxy.VoxyPresence.PRESENT);
    }

    static void admitAndRegister(
            Predicate<String> isLoaded,
            Function<String, SourceAdmission.FamilyVerdict> preflight,
            Consumer<SourceAdmission.FamilyVerdict> recorder,
            Function<String, List<SourceIntegration>> integrationFactory,
            Consumer<SourceIntegration> registrar,
            long resourceEpoch,
            boolean voxyPresent) {
        Objects.requireNonNull(isLoaded, "isLoaded");
        Objects.requireNonNull(preflight, "preflight");
        Objects.requireNonNull(recorder, "recorder");
        Objects.requireNonNull(integrationFactory, "integrationFactory");
        Objects.requireNonNull(registrar, "registrar");

        Set<String> registeredIds = new HashSet<>();
        for (String id : ExtraFamilyPreflight.optionalModIds()) {
            if (!isLoaded.test(id)) {
                recorder.accept(
                        new SourceAdmission.FamilyVerdict(
                                "radiance_extra:" + id,
                                SourceAdmission.FamilyKind.OPTIONAL_ADAPTER,
                                SourceAdmission.Stage.POSTLOAD_HANDSHAKE,
                                SourceAdmission.Status.SKIPPED_ABSENT,
                                "未安装对应模组；适配器未加载",
                                List.of("mod:" + id + ":absent"),
                                resourceEpoch));
                continue;
            }

            SourceAdmission.FamilyVerdict stage1 = preflight.apply(id);
            if (stage1 == null || stage1.status() != SourceAdmission.Status.ADMITTED) {
                SourceAdmission.FamilyVerdict rejected =
                        stage1 != null
                                ? new SourceAdmission.FamilyVerdict(
                                        "radiance_extra:" + id,
                                        stage1.kind(),
                                        SourceAdmission.Stage.PRELOAD_PREFLIGHT,
                                        stage1.status(),
                                        stage1.reason(),
                                        stage1.evidence(),
                                        resourceEpoch)
                                : new SourceAdmission.FamilyVerdict(
                                        "radiance_extra:" + id,
                                        SourceAdmission.FamilyKind.OPTIONAL_ADAPTER,
                                        SourceAdmission.Stage.PRELOAD_PREFLIGHT,
                                        SourceAdmission.Status.REJECTED_PREFLIGHT,
                                        "Preflight returned no verdict for " + id,
                                        List.of("preflight:null"),
                                        resourceEpoch);
                recorder.accept(rejected);
                continue;
            }

            if ("voxy".equals(id) && !voxyPresent) {
                recorder.accept(
                        new SourceAdmission.FamilyVerdict(
                                "radiance_extra:voxy",
                                SourceAdmission.FamilyKind.OPTIONAL_ADAPTER,
                                SourceAdmission.Stage.POSTLOAD_HANDSHAKE,
                                SourceAdmission.Status.REJECTED_HANDSHAKE,
                                "Voxy presence check failed during post-load handshake",
                                List.of("voxy:presence_false"),
                                resourceEpoch));
                continue;
            }

            if ("create".equals(id) || "ponder".equals(id)) {
                SourceAdmission.FamilyVerdict catnip = preflight.apply("catnip");
                if (catnip == null || catnip.status() != SourceAdmission.Status.ADMITTED) {
                    recorder.accept(
                            new SourceAdmission.FamilyVerdict(
                                    "radiance_extra:" + id,
                                    SourceAdmission.FamilyKind.OPTIONAL_ADAPTER,
                                    SourceAdmission.Stage.POSTLOAD_HANDSHAKE,
                                    SourceAdmission.Status.REJECTED_HANDSHAKE,
                                    "Catnip companion preflight failed for " + id,
                                    catnip == null ? List.of("catnip:null") : catnip.evidence(),
                                    resourceEpoch));
                    continue;
                }
            }

            recorder.accept(
                    new SourceAdmission.FamilyVerdict(
                            "radiance_extra:" + id,
                            SourceAdmission.FamilyKind.OPTIONAL_ADAPTER,
                            SourceAdmission.Stage.POSTLOAD_HANDSHAKE,
                            SourceAdmission.Status.ADMITTED,
                            "来源已通过预检与加载后握手；是否使用以运行记录为准",
                            stage1.evidence(),
                            resourceEpoch));

            for (SourceIntegration integration : integrationFactory.apply(id)) {
                if (integration != null && registeredIds.add(integration.id())) {
                    registrar.accept(integration);
                }
            }
        }
    }

    private static List<SourceIntegration> integrationsForFamily(String id) {
        return switch (id) {
            case "sable" -> List.of(new com.radiance.extra.integration.SubsceneIntegration());
            case "flywheel" -> List.of(new com.radiance.extra.integration.InstancingIntegration());
            case "simulated" -> List.of(new com.radiance.extra.integration.SimulatedIntegration());
            case "aeronautics" ->
                    List.of(new com.radiance.extra.integration.AeronauticsIntegration());
            case "veil" -> List.of(new com.radiance.extra.integration.VeilIntegration());
            case "voxy" -> List.of(new com.radiance.extra.integration.DistantSceneIntegration());
            case "ponder" -> List.of(new com.radiance.extra.integration.OutlineIntegration());
            case "create" ->
                    List.of(
                            new com.radiance.extra.integration.OutlineIntegration(),
                            new com.radiance.extra.integration.CreateLivingLayerIntegration());
            default -> List.of();
        };
    }
}
