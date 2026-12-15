package com.radiance.extra.compatibility.ponder;

import static org.junit.jupiter.api.Assertions.*;
import static org.objectweb.asm.Opcodes.*;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.*;

/** Supplemental wiring guard; actual rendering is exercised by the isolated Catnip smoke. */
class PonderDefaultContractTest {
    @Test
    void reviewedRenderTypeMixinOnlyExposesTheOriginalFactory() throws Exception {
        var path = "/net/createmod/ponder/mixin/client/accessor/RenderTypeAccessor.class";
        try (var stream = getClass().getResourceAsStream(path)) {
            assertNotNull(stream);
            byte[] bytes = stream.readAllBytes();
            var node = new org.objectweb.asm.tree.ClassNode();
            new org.objectweb.asm.ClassReader(bytes).accept(node, 0);
            assertTrue(node.fields.isEmpty());
            assertEquals(1, node.methods.size());
            var method = node.methods.getFirst();
            assertEquals(ACC_PUBLIC | ACC_STATIC, method.access);
            assertEquals(
                    "(Ljava/lang/String;Lcom/mojang/blaze3d/vertex/VertexFormat;"
                            + "Lcom/mojang/blaze3d/vertex/VertexFormat$Mode;IZZ"
                            + "Lnet/minecraft/client/renderer/RenderType$CompositeState;)"
                            + "Lnet/minecraft/client/renderer/RenderType$CompositeRenderType;",
                    method.desc);
            assertEquals("catnip$create", method.name);
            assertEquals(1, method.visibleAnnotations.size());
            var invoker = method.visibleAnnotations.getFirst();
            assertEquals("Lorg/spongepowered/asm/mixin/gen/Invoker;", invoker.desc);
            assertEquals(java.util.List.of("value", "create"), invoker.values);
            var instructions = new java.util.ArrayList<AbstractInsnNode>();
            for (var op : method.instructions) if (op.getOpcode() >= 0) instructions.add(op);
            assertEquals(
                    java.util.List.of(NEW, DUP, LDC, INVOKESPECIAL, ATHROW),
                    instructions.stream().map(AbstractInsnNode::getOpcode).toList());
            assertEquals("java/lang/AssertionError", ((TypeInsnNode) instructions.getFirst()).desc);
            assertInstanceOf(String.class, ((LdcInsnNode) instructions.get(2)).cst);
            var init = (MethodInsnNode) instructions.get(3);
            assertEquals("java/lang/AssertionError", init.owner);
            assertEquals("<init>", init.name);
            assertEquals("(Ljava/lang/Object;)V", init.desc);
            assertTrue(method.tryCatchBlocks.isEmpty());
            try (var plugin =
                    getClass()
                            .getResourceAsStream(
                                    "/com/radiance/extra/mixin/ExtraMixinPlugin.class")) {
                assertNotNull(plugin);
                var registration = new org.objectweb.asm.tree.ClassNode();
                new org.objectweb.asm.ClassReader(plugin).accept(registration, 0);
                var onLoad =
                        registration.methods.stream()
                                .filter(m -> m.name.equals("onLoad"))
                                .findFirst()
                                .orElseThrow();
                var constants = new java.util.ArrayList<Object>();
                for (var instruction : onLoad.instructions)
                    if (instruction instanceof org.objectweb.asm.tree.LdcInsnNode value)
                        constants.add(value.cst);
                assertFalse(
                        constants.contains(path.substring(1)),
                        "A pure invoker must not need per-build registration");
            }
        }
    }

    @Test
    void activeConfigurationCannotInstallArchivedPtHooks() throws Exception {
        try (var stream = getClass().getResourceAsStream("/radiance_extra.mixins.json")) {
            assertNotNull(stream);
            var client =
                    JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                            .getAsJsonObject()
                            .getAsJsonArray("client");
            var names = new java.util.HashSet<String>();
            client.forEach(value -> names.add(value.getAsString()));
            assertFalse(names.contains("compatibility.ponder.PonderScenePathTracingMixins"));
            assertFalse(names.contains("compatibility.ponder.PonderUILifecycleMixins"));
            assertTrue(names.contains("compatibility.catnip.CatnipRasterScreenMixins"));
            assertTrue(names.contains("compatibility.ponder.PonderUIRenderHelperMixins"));
        }
    }
}
