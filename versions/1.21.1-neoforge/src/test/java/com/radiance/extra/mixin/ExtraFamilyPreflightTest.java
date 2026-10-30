package com.radiance.extra.mixin;

import static org.junit.jupiter.api.Assertions.*;

import com.radiance.api.render.SourceIntegration;
import com.radiance.extra.RadianceExtra;
import com.radiance.render.contract.SourceAdmission;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

class ExtraFamilyPreflightTest {
    private static Map<String, byte[]> loadCompatibilityClassBytes() throws Exception {
        String raw = System.getProperty("radiance.test.compatibilityArtifacts", "");
        assertFalse(raw.isBlank(), "Expected radiance.test.compatibilityArtifacts property");
        Map<String, byte[]> entries = new HashMap<>();
        for (String path : raw.split(Pattern.quote(File.pathSeparator))) {
            try (var in = java.nio.file.Files.newInputStream(Path.of(path))) {
                collectClasses(in, entries);
            }
        }
        return entries;
    }

    private static void collectClasses(InputStream stream, Map<String, byte[]> entries)
            throws Exception {
        try (var zip = new ZipInputStream(stream)) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                String name = entry.getName();
                if (name.endsWith(".class")) {
                    entries.put(name, zip.readAllBytes());
                } else if (name.startsWith("META-INF/jarjar/") && name.endsWith(".jar")) {
                    collectClasses(new ByteArrayInputStream(zip.readAllBytes()), entries);
                }
            }
        }
    }

    private static ClassLoader noLoadClassLoader(Map<String, byte[]> resources) {
        return new ClassLoader(null) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) {
                throw new AssertionError("Preflight must NEVER load class: " + name);
            }

            @Override
            protected Class<?> findClass(String name) {
                throw new AssertionError("Preflight must NEVER find/load class: " + name);
            }

            @Override
            public InputStream getResourceAsStream(String name) {
                byte[] bytes = resources.get(name);
                return bytes == null ? null : new ByteArrayInputStream(bytes);
            }
        };
    }

    private static byte[] incompatibleClientSubLevelBytes() {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(
                Opcodes.V21,
                Opcodes.ACC_PUBLIC,
                "dev/ryanhcode/sable/sublevel/ClientSubLevel",
                null,
                "dev/ryanhcode/sable/sublevel/SubLevel",
                new String[] {"dev/ryanhcode/sable/companion/ClientSubLevelAccess"});
        // Deliberately omit getRenderData() and getLevel() to simulate an incompatible Sable
        // update.
        cw.visitEnd();
        return cw.toByteArray();
    }

    @Test
    void allCompatibilityFamiliesPassPreflightWithoutLoadingTargetClasses() throws Exception {
        ClassLoader loader = noLoadClassLoader(loadCompatibilityClassBytes());

        for (String family : ExtraFamilyPreflight.allFamilies()) {
            var verdict = ExtraFamilyPreflight.inspectWithLoader(family, loader);
            assertEquals(
                    SourceAdmission.Status.ADMITTED,
                    verdict.status(),
                    "Expected preflight ADMITTED for "
                            + family
                            + " but got "
                            + verdict.status()
                            + " ("
                            + verdict.reason()
                            + ", evidence="
                            + verdict.evidence()
                            + ")");
        }

        for (String mixin :
                List.of(
                        "com.radiance.extra.mixins.compatibility.aeronautics.LevititeMotionAccessor",
                        "com.radiance.extra.mixins.compatibility.catnip.OutlinerRenderMixins",
                        "com.radiance.extra.mixins.compatibility.create.CreateValueBoxMixins",
                        "com.radiance.extra.mixins.compatibility.flywheel.FlywheelVisualOwnershipMixins",
                        "com.radiance.extra.mixins.compatibility.ponder.PonderUIRenderHelperMixins",
                        "com.radiance.extra.mixins.compatibility.sable.SableSplitHandoffMixins",
                        "com.radiance.extra.mixins.compatibility.sable.SableFlywheelEmbeddingMixins",
                        "com.radiance.extra.mixins.compatibility.simulated.SimulatedSpringTemplateMixins",
                        "com.radiance.extra.mixins.compatibility.simulated.SimulatedSimpleSubLevelGroupMixins",
                        "com.radiance.extra.mixins.compatibility.veil.VeilRenderSystemMixins",
                        "com.radiance.extra.mixins.compatibility.veil.VeilWorldBlockLayersMixins",
                        "com.radiance.extra.mixins.compatibility.voxy.VoxyClientMixins")) {
            assertTrue(
                    ExtraMixinPlugin.shouldApplyWithLoader(
                            "net.minecraft.world.level.Level", mixin, loader),
                    "Expected mixin enabled cleanly by preflight: " + mixin);
        }
    }

    @Test
    void mutatedTargetRejectsAffectedFamilyWithoutCrashingOrBlockingHealthySiblings()
            throws Exception {
        Map<String, byte[]> mutatedBytes = new HashMap<>(loadCompatibilityClassBytes());
        mutatedBytes.put(
                "dev/ryanhcode/sable/sublevel/ClientSubLevel.class",
                incompatibleClientSubLevelBytes());
        ClassLoader mutatedLoader = noLoadClassLoader(mutatedBytes);

        var sableVerdict = ExtraFamilyPreflight.inspectWithLoader("sable", mutatedLoader);
        assertEquals(SourceAdmission.Status.REJECTED_PREFLIGHT, sableVerdict.status());
        assertTrue(
                sableVerdict.evidence().stream()
                        .anyMatch(entry -> entry.contains("ClientSubLevel:getRenderData")));

        assertFalse(
                ExtraMixinPlugin.shouldApplyWithLoader(
                        "dev.ryanhcode.sable.sublevel.ClientSubLevel",
                        "com.radiance.extra.mixins.compatibility.sable.SableSplitHandoffMixins",
                        mutatedLoader));
        assertFalse(
                ExtraMixinPlugin.shouldApplyWithLoader(
                        "com.radiance.extra.compatibility.flywheel.RadianceFlywheelEngine$Embedding",
                        "com.radiance.extra.mixins.compatibility.sable.SableFlywheelEmbeddingMixins",
                        mutatedLoader));
        assertFalse(
                ExtraMixinPlugin.shouldApplyWithLoader(
                        "dev.simulated_team.simulated.util.SimpleSubLevelGroupRenderer",
                        "com.radiance.extra.mixins.compatibility.simulated.SimulatedSimpleSubLevelGroupMixins",
                        mutatedLoader));

        // Unrelated sibling families remain admitted cleanly.
        assertTrue(
                ExtraMixinPlugin.shouldApplyWithLoader(
                        "dev.engine_room.flywheel.impl.visualization.storage.BlockEntityStorage",
                        "com.radiance.extra.mixins.compatibility.flywheel.FlywheelVisualOwnershipMixins",
                        mutatedLoader));
        assertTrue(
                ExtraMixinPlugin.shouldApplyWithLoader(
                        "net.createmod.catnip.outliner.Outliner",
                        "com.radiance.extra.mixins.compatibility.catnip.OutlinerRenderMixins",
                        mutatedLoader));

        // Stage 2 handshake skips registering rejected 'sable' while admitting healthy families.
        Map<String, SourceAdmission.FamilyVerdict> recorded = new LinkedHashMap<>();
        List<String> registered = new ArrayList<>();
        Method handshake =
                RadianceExtra.class.getDeclaredMethod(
                        "admitAndRegister",
                        java.util.function.Predicate.class,
                        java.util.function.Function.class,
                        java.util.function.Consumer.class,
                        java.util.function.Function.class,
                        java.util.function.Consumer.class,
                        long.class,
                        boolean.class);
        handshake.setAccessible(true);
        handshake.invoke(
                null,
                (java.util.function.Predicate<String>) id -> !"absent_mod".equals(id),
                (java.util.function.Function<String, SourceAdmission.FamilyVerdict>)
                        family -> ExtraFamilyPreflight.inspectWithLoader(family, mutatedLoader),
                (java.util.function.Consumer<SourceAdmission.FamilyVerdict>)
                        v -> recorded.put(v.family(), v),
                (java.util.function.Function<String, List<SourceIntegration>>)
                        id -> List.of((SourceIntegration) () -> "fake:" + id),
                (java.util.function.Consumer<SourceIntegration>)
                        integration -> registered.add(integration.id()),
                7L,
                true);

        assertEquals(
                SourceAdmission.Status.REJECTED_PREFLIGHT,
                recorded.get("radiance_extra:sable").status());
        assertFalse(registered.contains("fake:sable"));
        assertEquals(
                SourceAdmission.Status.ADMITTED, recorded.get("radiance_extra:flywheel").status());
        assertTrue(registered.contains("fake:flywheel"));
        assertTrue(registered.contains("fake:create"));
        assertTrue(registered.contains("fake:voxy"));
    }
}
