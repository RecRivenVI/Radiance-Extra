package com.radiance.extra.compatibility.voxy;

import static org.junit.jupiter.api.Assertions.*;

import com.radiance.api.render.RenderPlatform;
import com.radiance.client.pipeline.Module;
import com.radiance.client.pipeline.Pipeline;
import com.radiance.client.pipeline.config.AttributeConfig;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VoxyPipelineGateTest {
    @Test
    void externalAndRasterPipelinesCannotReadCompactProxyBuffers(@TempDir Path tempDir)
            throws Exception {
        var previous = Pipeline.INSTANCE;
        try {
            var constructor = Pipeline.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            Pipeline.INSTANCE = constructor.newInstance();
            assertFalse(Pipeline.supportsVoxyGeometry());
            assertFalse(RenderPlatform.worldCapabilities().supportsDistantLodScene());

            var module = new Module();
            module.name = "render_pipeline.module.ray_tracing.name";
            var path = new AttributeConfig();
            path.name = "render_pipeline.module.ray_tracing.attribute.shader_pack_path";
            module.attributeConfigs = List.of(path);
            Pipeline.INSTANCE.getModules().add(module);

            for (String supported : List.of("", "shaders/world/ray_tracing/default.zip")) {
                path.value = supported;
                assertTrue(Pipeline.supportsVoxyGeometry(), supported);
                assertTrue(RenderPlatform.worldCapabilities().supportsDistantLodScene(), supported);
            }

            for (String external :
                    List.of(
                            "shaderpacks/vanilla-pt.zip",
                            "shaderpacks/default.zip",
                            "shaders/world/ray_tracing/custom.zip")) {
                path.value = external;
                assertFalse(Pipeline.supportsVoxyGeometry(), external);
                assertFalse(RenderPlatform.worldCapabilities().supportsDistantLodScene(), external);
            }

            Path capPack = tempDir.resolve("capable-pack");
            Files.createDirectories(capPack);
            Files.writeString(
                    capPack.resolve("configs.json"),
                    """
                    {
                      "radiance": {
                        "shader_pack": true,
                        "contract_version": 1,
                        "stage": "world_path_tracing",
                        "capabilities": {
                          "compact_geometry": true,
                          "distant_lod_materials": true,
                          "near_field_mask_generation": true
                        },
                        "contract": {
                          "coordinate_space": "world_camera_relative",
                          "color_space": "linear_hdr_rec709",
                          "motion_vector_space": "uv_previous_minus_current",
                          "extent_policy": "reference_render_extent",
                          "sync_policy": "explicit_stage_barriers",
                          "fallback_policy": "preserve_active_or_default"
                        }
                      },
                      "supports_compact_geometry": true,
                      "passes": [
                        {
                          "type": "ray_tracing",
                          "name": "world",
                          "rgen": "world/world.rgen",
                          "default_hit_group": "default",
                          "hit_groups": { "default": { "type": "triangle", "shaders": { "rchit": "world/default.rchit" } } },
                          "miss": [ { "name": "world", "shader": "world/world.rmiss" } ]
                        }
                      ]
                    }
                    """);
            path.value = capPack.toAbsolutePath().toString();
            assertTrue(Pipeline.supportsVoxyGeometry());
            assertTrue(RenderPlatform.worldCapabilities().supportsDistantLodScene());

            Path partialPack = tempDir.resolve("partial-pack");
            Files.createDirectories(partialPack);
            Files.writeString(
                    partialPack.resolve("configs.json"),
                    Files.readString(capPack.resolve("configs.json"))
                            .replace(
                                    "\"near_field_mask_generation\": true",
                                    "\"near_field_mask_generation\": false"));
            path.value = partialPack.toAbsolutePath().toString();
            assertFalse(Pipeline.supportsVoxyGeometry());
            assertFalse(RenderPlatform.worldCapabilities().supportsDistantLodScene());
        } finally {
            Pipeline.INSTANCE = previous;
        }
    }
}
