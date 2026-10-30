package com.radiance.extra.audit;

import com.radiance.audit.AuditConfiguration;
import com.radiance.audit.ExperimentAccess;
import com.radiance.audit.ProbeSources;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

@Mod(value = "radiance_extra_probe", dist = Dist.CLIENT)
public final class RadianceExtraProbe {
    static final boolean CROSS_SPACE_REQUESTED =
            Boolean.getBoolean("radiance.audit.r222CrossSpace");

    public RadianceExtraProbe() {
        if (!AuditConfiguration.enabled() || !ExperimentAccess.permitted()) return;
        LineWorldProbe.register();
        if (CROSS_SPACE_REQUESTED) {
            ModList mods = ModList.get();
            if (!mods.isLoaded("sable") || !mods.isLoaded("create") || !mods.isLoaded("flywheel")) {
                throw new IllegalStateException(
                        "The cross-space probe requires Sable, Create and Flywheel");
            }
            R222CrossSpaceProbe.register();
        }
        ProbeSources.register(
                mc -> {
                    if (net.neoforged.fml.ModList.get().isLoaded("sable"))
                        LargeSublevelProbe.poll(mc);
                    SpringMenuProbe.poll(mc);
                    DiagramParityProbe.poll(mc);
                },
                mc -> {
                    if (Boolean.getBoolean("radiance.audit.veilResources")
                            && net.neoforged.fml.ModList.get().isLoaded("veil"))
                        VeilResourceProbe.poll(mc);
                    CatnipRasterProbe.poll(mc);
                    RasterSimulatedProbe.poll(mc);
                    SpringWorldProbe.poll(mc);
                    if (net.neoforged.fml.ModList.get().isLoaded("aeronautics")) {
                        LevititeWorldProbe.poll(mc);
                        LevititeStressProbe.poll(mc);
                        LevititePonderProbe.poll(mc);
                    }
                    LineWorldProbe.poll(mc);
                    VoxyWorldProbe.poll(mc);
                    if (net.neoforged.fml.ModList.get().isLoaded("sable")) {
                        SableHandoffProbe.poll(mc);
                        PlatformSourceProbe.poll(mc);
                    }
                    if (CROSS_SPACE_REQUESTED) R222CrossSpaceProbe.poll(mc);
                });
    }
}
