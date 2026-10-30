package com.radiance.extra.audit;

import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radiance.api.render.SourceHooks;
import com.radiance.audit.ExperimentAccess;
import com.radiance.client.constant.Constants;
import com.radiance.client.pipeline.Pipeline;
import com.radiance.client.proxy.world.EntityProxy;
import com.radiance.client.render.LineAudit;
import com.radiance.client.render.LineSources;
import com.radiance.client.vertex.LineSectionReference;
import com.radiance.extra.compatibility.flywheel.FlywheelHandoffs;
import com.radiance.extra.compatibility.sable.SableSceneRegistry;
import com.radiance.extra.compatibility.sable.SableSubLevelBridge;
import com.radiance.extra.mixin.ExtraFamilyPreflight;
import com.radiance.render.contract.SourceAdmission;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** Formal full-PT cross-space verification probe for Wave 4 (R2.2.2). */
public final class R222CrossSpaceProbe {
    private static final boolean ENABLED =
            RadianceExtraProbe.CROSS_SPACE_REQUESTED && ExperimentAccess.permitted();
    private static final boolean CAPTURE_CRACKS =
            Boolean.getBoolean("radiance.audit.r222CrackReadback");
    private static final boolean MOVE_WHILE_CRACKING =
            Boolean.getBoolean("radiance.audit.r222MoveWhileCracking");
    private static final boolean STATIC_OPTICS =
            Boolean.getBoolean("radiance.audit.r222StaticOptics");
    private static final boolean OPTICAL_WITHOUT_ENTITIES =
            Boolean.getBoolean("radiance.audit.r222OpticalNoEntities");
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static final Vector3d BASE_WORLD_POS = new Vector3d(4.5, 72.5, 0.5);
    private static final long GLOBAL_TIMEOUT_NS = 240_000_000_000L;
    private static final long STEP_TIMEOUT_NS = 30_000_000_000L;
    private static final long WAIT_LOG_INTERVAL_NS = 5_000_000_000L;
    private static final int CRACK_ID_CHEST = 9101;
    private static final int CRACK_ID_COG = 9102;
    private static final int CRACK_ID_PLANKS = 9103;

    private static int step;
    private static int frames;
    private static long started;
    private static long stepStarted;
    private static long nextWaitLog;
    private static boolean done;
    private static boolean emitLines;
    private static CompletableFuture<?> pending;

    private static UUID subId;
    private static ServerSubLevel serverSub;
    private static BlockPos plotChestPos;
    private static BlockPos plotBannerPos;
    private static BlockPos plotSpawnerPos;
    private static BlockPos plotMotorPos;
    private static BlockPos plotShaftPos;
    private static BlockPos plotCogPos;
    private static BlockPos plotPlanksPos;
    private static BlockPos plotFencePos;

    private static int standId = -1;
    private static int zombieId = -1;
    private static int knotId = -1;
    private static int pigId = -1;

    private static Vector3d standPlotPos;
    private static Vector3d deckLocalPoint;
    private static Zombie serverDeckZombie;
    private static LeashFenceKnotEntity serverKnot;

    private static Quaterniond targetOrientation = new Quaterniond();
    private static long[] flywheelBaseline;
    private static long presentBeforeDestroy;
    private static long berCrackBefore;
    private static long blockCrackBefore;
    private static long berCrackAfterRelease;
    private static long blockCrackAfterRelease;
    private static boolean movedWhileCracking;
    private static double crackYaw = 52.0;
    private static BlockPos opticalPlotCenter;
    private static Vector3d opticalEye;

    private static final List<double[]> OPTICAL_POSES = new ArrayList<>();
    private static final Map<String, Integer> OPTICAL_ENTITY_COUNTS = new LinkedHashMap<>();
    private static final List<String> SCREENSHOTS = new ArrayList<>();
    private static final Map<String, Object> EVIDENCE = new LinkedHashMap<>();

    private R222CrossSpaceProbe() {}

    public static void register() {
        if (!ENABLED) return;
        NeoForge.EVENT_BUS.addListener(R222CrossSpaceProbe::renderLines);
    }

    public static void poll(Minecraft mc) {
        if (!ENABLED || done) return;
        try {
            pollInternal(mc);
        } catch (Throwable failure) {
            done = true;
            LOG.error("R222_CROSS_SPACE FAIL at step {}", step, failure);
            EVIDENCE.put("passed", false);
            EVIDENCE.put("failedStep", step);
            EVIDENCE.put("failure", failure.toString());
            try {
                writeEvidence();
            } catch (RuntimeException ignored) {
            }
            mc.stop();
        }
    }

    private static void pollInternal(Minecraft mc) throws Exception {
        long now = System.nanoTime();
        if (step == 0) {
            if (mc.level != null) {
                enterStep(1, now);
            } else if (mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                enterStep(1, now);
                mc.createWorldOpenFlows()
                        .openWorld("Audit Benchmark", () -> mc.setScreen(new TitleScreen()));
                return;
            } else {
                return;
            }
        }
        if (started == 0) {
            started = now;
            stepStarted = now;
            nextWaitLog = now + WAIT_LOG_INTERVAL_NS;
            mc.options.pauseOnLostFocus = false;
        }

        if (STATIC_OPTICS) {
            pollStaticOptics(mc, now);
            return;
        }

        var container = mc.level == null ? null : SubLevelContainer.getContainer(mc.level);
        ClientSubLevel clientSub =
                container != null
                                && subId != null
                                && container.getSubLevel(subId) instanceof ClientSubLevel cs
                        ? cs
                        : null;
        if (now >= nextWaitLog) {
            nextWaitLog = now + WAIT_LOG_INTERVAL_NS;
            LOG.info("R222_WAIT {}", waitState(mc, clientSub));
        }
        if (now - stepStarted > STEP_TIMEOUT_NS) {
            EVIDENCE.put("waitState", waitState(mc, clientSub));
            throw new IllegalStateException(
                    "R222CrossSpaceProbe step " + step + " timed out: " + waitState(mc, clientSub));
        }
        if (now - started > GLOBAL_TIMEOUT_NS) {
            EVIDENCE.put("waitState", waitState(mc, clientSub));
            throw new IllegalStateException("R222CrossSpaceProbe global timeout at step " + step);
        }

        if (mc.level == null || mc.player == null || mc.getOverlay() != null) return;
        if (Pipeline.isNativeRebuildActive()) return;
        if (pending != null) {
            if (!pending.isDone()) return;
            pending.join();
            pending = null;
        }

        keepDeckTracking(mc, clientSub);

        if (step == 1) {
            require(
                    mc.getWindow().getWidth() == 1920 && mc.getWindow().getHeight() == 1080,
                    "Expected 1920x1080 window");
            require(
                    mc.options.getSoundSourceVolume(SoundSource.MASTER) == 0.0f,
                    "Expected muted master volume");
            var preflight =
                    ExtraFamilyPreflight.admitFamily(
                            "sable", ExtraFamilyPreflight.class.getClassLoader());
            require(
                    preflight.status() == SourceAdmission.Status.ADMITTED,
                    "Sable family preflight not admitted: " + preflight.reason());
            EVIDENCE.put("sablePreflight", preflight.status().name());
            var server = Objects.requireNonNull(mc.getSingleplayerServer());
            pending = CompletableFuture.runAsync(() -> setupSceneA(server), server);
            enterStep(2, now);
            return;
        }

        if (step == 2) {
            if (clientSub == null || SableSceneRegistry.sharedSpace(clientSub) == null) return;
            Entity zombie = mc.level.getEntity(zombieId);
            BlockEntity shaftBe = mc.level.getBlockEntity(plotShaftPos);
            BlockEntity cogBe = mc.level.getBlockEntity(plotCogPos);
            if (zombie == null || shaftBe == null || cogBe == null) return;

            var server = Objects.requireNonNull(mc.getSingleplayerServer());
            pending =
                    CompletableFuture.runAsync(
                            () -> spawnSubLevelEntities(server.overworld()), server);
            enterStep(3, now);
            return;
        }

        if (step == 3) {
            Entity stand = mc.level.getEntity(standId);
            Entity knot = mc.level.getEntity(knotId);
            Entity zombie = mc.level.getEntity(zombieId);
            BlockEntity shaftBe = mc.level.getBlockEntity(plotShaftPos);
            BlockEntity cogBe = mc.level.getBlockEntity(plotCogPos);
            if (stand == null
                    || knot == null
                    || zombie == null
                    || shaftBe == null
                    || cogBe == null) {
                return;
            }
            if (++frames < 45) return;

            long[] handoff = FlywheelHandoffs.counters();
            require(
                    handoff[7] >= 4,
                    "Expected at least 4 active Flywheel visualizers, got " + handoff[7]);
            require(
                    SourceHooks.ownsBlockEntity(mc.level, shaftBe)
                            && SourceHooks.ownsBlockEntity(mc.level, cogBe),
                    "Sublevel shaft and cogwheel must be owned by Flywheel integration");
            flywheelBaseline = FlywheelHandoffs.engineWorkCounters();
            EVIDENCE.put("flywheelBaseline", flywheelBaseline);

            var server = Objects.requireNonNull(mc.getSingleplayerServer());
            targetOrientation = eulerTilt(36.0, 22.0, 18.0);
            Quaterniond nextQ = new Quaterniond(targetOrientation);
            pending =
                    CompletableFuture.runAsync(
                            () -> poseSubLevelAndDeck(server.overworld(), BASE_WORLD_POS, nextQ),
                            server);
            enterStep(4, now);
            return;
        }

        if (step == 4) {
            if (clientSub == null || !orientationSynced(clientSub, targetOrientation)) return;
            if (++frames < 25) return;

            Entity stand = Objects.requireNonNull(mc.level.getEntity(standId));
            Entity zombie = Objects.requireNonNull(mc.level.getEntity(zombieId));
            var standTransform =
                    SableSubLevelBridge.entityRenderTransform(
                            stand, 0.5f, stand.getX(), stand.getY(), stand.getZ());
            require(
                    standTransform != null
                            && standTransform.rotatesModel()
                            && standTransform.placement() != null,
                    "Contained ArmorStand must rotate with sublevel and have RenderSpace placement");
            var zombieTransform =
                    SableSubLevelBridge.entityRenderTransform(
                            zombie, 0.5f, zombie.getX(), zombie.getY(), zombie.getZ());
            require(
                    zombieTransform != null
                            && !zombieTransform.rotatesModel()
                            && zombieTransform.placement() == null,
                    "Deck Zombie must remain upright (rotatesModel=false, placement=null)");
            EVIDENCE.put("containedArmorStandRotatesModel", true);
            EVIDENCE.put("deckZombieRotatesModel", false);

            long[] afterTilt = FlywheelHandoffs.engineWorkCounters();
            require(
                    afterTilt[1] == flywheelBaseline[1],
                    "Parent tilt rebuilt/uploaded Flywheel models: "
                            + flywheelBaseline[1]
                            + " -> "
                            + afterTilt[1]);
            EVIDENCE.put("flywheelUploadsAfterParentTilt", afterTilt[1] - flywheelBaseline[1]);

            snap(mc, "r222-scene-a-tilted-parent-only.png");
            mc.level.blockEvent(plotChestPos, Blocks.CHEST, 1, 1);
            var server = Objects.requireNonNull(mc.getSingleplayerServer());
            pending =
                    CompletableFuture.runAsync(
                            () -> server.overworld().blockEvent(plotChestPos, Blocks.CHEST, 1, 1),
                            server);
            enterStep(5, now);
            return;
        }

        if (step == 5) {
            if (++frames < 25) return;
            snap(mc, "r222-scene-a-chest-local.png");

            var server = Objects.requireNonNull(mc.getSingleplayerServer());
            targetOrientation = eulerTilt(52.0, 28.0, -16.0);
            Quaterniond nextQ = new Quaterniond(targetOrientation);
            pending =
                    CompletableFuture.runAsync(
                            () -> poseSubLevelAndDeck(server.overworld(), BASE_WORLD_POS, nextQ),
                            server);
            enterStep(6, now);
            return;
        }

        if (step == 6) {
            if (clientSub == null || !orientationSynced(clientSub, targetOrientation)) return;
            if (++frames < 25) return;
            long[] afterSimultaneous = FlywheelHandoffs.engineWorkCounters();
            require(
                    afterSimultaneous[1] == flywheelBaseline[1],
                    "Simultaneous tilt+anim uploaded Flywheel models");
            EVIDENCE.put(
                    "flywheelUploadsAfterTiltedAnim", afterSimultaneous[1] - flywheelBaseline[1]);
            snap(mc, "r222-scene-a-tilted-anim.png");

            var server = Objects.requireNonNull(mc.getSingleplayerServer());
            pending =
                    CompletableFuture.runAsync(
                            () -> {
                                if (server.overworld().getBlockEntity(plotMotorPos)
                                        instanceof CreativeMotorBlockEntity motor) {
                                    motor.generatedSpeed.setValue(0);
                                    motor.sendData();
                                }
                            },
                            server);
            enterStep(7, now);
            return;
        }

        if (step == 7) {
            if (++frames < 25) return;
            long[] afterStop = FlywheelHandoffs.engineWorkCounters();
            require(
                    afterStop[1] == flywheelBaseline[1],
                    "Motor speed stop uploaded Flywheel models");
            EVIDENCE.put("flywheelUploadsAfterMotorStop", afterStop[1] - flywheelBaseline[1]);
            presentBeforeDestroy = FlywheelHandoffs.counters()[7];

            var server = Objects.requireNonNull(mc.getSingleplayerServer());
            pending =
                    CompletableFuture.runAsync(
                            () -> server.overworld().destroyBlock(plotShaftPos, false), server);
            enterStep(8, now);
            return;
        }

        if (step == 8) {
            if (++frames < 30) return;
            require(
                    mc.level.getBlockEntity(plotShaftPos) == null,
                    "Destroyed sublevel shaft block entity still present on client");
            long presentAfter = FlywheelHandoffs.counters()[7];
            require(
                    presentAfter == presentBeforeDestroy - 1,
                    "Expected Flywheel visualizer count to decrease by 1: "
                            + presentBeforeDestroy
                            + " -> "
                            + presentAfter);
            EVIDENCE.put("flywheelVisualizersBeforeDestroy", presentBeforeDestroy);
            EVIDENCE.put("flywheelVisualizersAfterDestroy", presentAfter);
            snap(mc, "r222-scene-a-flywheel-destroyed.png");

            var server = Objects.requireNonNull(mc.getSingleplayerServer());
            pending = CompletableFuture.runAsync(() -> setupSceneB(server), server);
            enterStep(9, now);
            return;
        }

        if (step == 9) {
            emitLines = true;
            if (mc.level.getEntity(knotId) == null || mc.level.getEntity(pigId) == null) return;
            if (++frames < 25) return;

            long[][] lineSnapshot = LineAudit.snapshot();
            long[] neoStats = lineSnapshot[LineSources.NEOFORGE_EVENT.id()];
            EVIDENCE.put("lineVertices", neoStats[3]);
            EVIDENCE.put("lineExplicitReferences", neoStats[4]);
            EVIDENCE.put("lineInvalidInputs", neoStats[2]);
            require(neoStats[4] > 0, "Expected explicit LineSectionReference submissions > 0");
            require(neoStats[2] == 0, "Expected zero invalid line inputs, got " + neoStats[2]);
            snap(mc, "r222-scene-b-lines-leash.png");

            berCrackBefore = EntityProxy.spatialBerCrumblingSubmitted();
            blockCrackBefore = EntityProxy.spatialBlockCrumblingSubmitted();
            applyCracks(mc, 6);
            crackYaw = 18.0;
            targetOrientation = eulerTilt(crackYaw, 20.0, -12.0);
            var server = Objects.requireNonNull(mc.getSingleplayerServer());
            Quaterniond nextQ = new Quaterniond(targetOrientation);
            pending =
                    CompletableFuture.runAsync(
                            () -> poseSubLevelAndDeck(server.overworld(), BASE_WORLD_POS, nextQ),
                            server);
            enterStep(10, now);
            return;
        }

        if (step == 10) {
            if (clientSub == null || !orientationSynced(clientSub, targetOrientation)) return;
            applyCracks(mc, 6);
            if (++frames == 15 && CAPTURE_CRACKS && !movedWhileCracking)
                requestCrackReadback(mc, "cracks-held");
            if (frames < 25) return;

            long berNow = EntityProxy.spatialBerCrumblingSubmitted();
            long blockNow = EntityProxy.spatialBlockCrumblingSubmitted();
            EVIDENCE.put("spatialBerCrumblingDelta", berNow - berCrackBefore);
            EVIDENCE.put("spatialBlockCrumblingDelta", blockNow - blockCrackBefore);
            require(
                    berNow > berCrackBefore,
                    "Expected spatial BER crumbling submissions to increase");
            require(
                    blockNow > blockCrackBefore,
                    "Expected spatial block crumbling submissions to increase");
            if (movedWhileCracking) {
                EVIDENCE.put("crackPoseChangedWhileHeld", true);
                snap(mc, "r222-scene-b-cracks-active-moved.png");
            } else {
                snap(mc, "r222-scene-b-cracks-active.png");
                if (MOVE_WHILE_CRACKING) {
                    movedWhileCracking = true;
                    frames = 0;
                    targetOrientation = eulerTilt(47.0, 30.0, -19.0);
                    var server = Objects.requireNonNull(mc.getSingleplayerServer());
                    var pose = new Quaterniond(targetOrientation);
                    var position = new Vector3d(BASE_WORLD_POS).add(0.55, 0.25, 0.0);
                    pending =
                            CompletableFuture.runAsync(
                                    () -> poseSubLevelAndDeck(server.overworld(), position, pose),
                                    server);
                    return;
                }
            }

            applyCracks(mc, -1);
            enterStep(11, now);
            return;
        }

        if (step == 11) {
            frames++;
            if (frames == 15 && CAPTURE_CRACKS) requestCrackReadback(mc, "cracks-released");
            if (frames == 10) {
                berCrackAfterRelease = EntityProxy.spatialBerCrumblingSubmitted();
                blockCrackAfterRelease = EntityProxy.spatialBlockCrumblingSubmitted();
                return;
            }
            if (frames < 25) return;

            long berStable = EntityProxy.spatialBerCrumblingSubmitted();
            long blockStable = EntityProxy.spatialBlockCrumblingSubmitted();
            require(
                    berStable == berCrackAfterRelease,
                    "Spatial BER crumbling leaked after release: "
                            + berCrackAfterRelease
                            + " -> "
                            + berStable);
            require(
                    blockStable == blockCrackAfterRelease,
                    "Spatial block crumbling leaked after release: "
                            + blockCrackAfterRelease
                            + " -> "
                            + blockStable);
            EVIDENCE.put("crumblingZeroDeltaAfterRelease", true);
            snap(mc, "r222-scene-b-cracks-released.png");

            emitLines = false;
            var server = Objects.requireNonNull(mc.getSingleplayerServer());
            pending = CompletableFuture.runAsync(() -> setupSceneC(server), server);
            enterStep(12, now);
            return;
        }

        if (step == 12) {
            if (++frames < 25) return;
            snap(mc, "r222-scene-c-glow-wall.png");

            mc.options.setCameraType(CameraType.FIRST_PERSON);
            var server = Objects.requireNonNull(mc.getSingleplayerServer());
            pending =
                    CompletableFuture.runAsync(
                            () -> {
                                runCommand(server, "gamemode survival @a");
                                runCommand(
                                        server,
                                        "item replace entity @a weapon.mainhand with minecraft:diamond_sword");
                                runCommand(server, "effect give @a minecraft:glowing 60 0 true");
                                runCommand(server, "tp @a 0.5 70.0 9.5 facing 0.5 71.5 2.0");
                                for (var player : server.getPlayerList().getPlayers()) {
                                    player.setGlowingTag(true);
                                }
                            },
                            server);
            enterStep(13, now);
            return;
        }

        if (step == 13) {
            ++frames;
            if (frames == 10 && Boolean.getBoolean("radiance.audit.capture")) {
                Files.writeString(
                        mc.gameDirectory.toPath().resolve("radiance-nrd-capture.request"),
                        "r222-diag\n");
                Files.writeString(
                        mc.gameDirectory.toPath().resolve("radiance-world-capture.request"),
                        "r222-diag\n");
            }
            if (frames < 25) return;
            require(
                    !EntityProxy.shouldEmitEntityOutline(
                            true, true, false, Constants.RayTracingFlags.PLAYER),
                    "First-person self player outline must be suppressed even when glowing");
            require(
                    EntityProxy.shouldEmitEntityOutline(
                            true, true, false, Constants.RayTracingFlags.PRIORITY_ONLY),
                    "Priority glowing outline must be permitted for non-self targets");
            EVIDENCE.put("firstPersonSelfOutlineSuppressed", true);
            snap(mc, "r222-scene-c-fp-self.png");

            finish(mc);
        }
    }

    private static void finish(Minecraft mc) {
        EVIDENCE.put("screenshots", List.copyOf(SCREENSHOTS));
        EVIDENCE.put("passed", true);
        writeEvidence();
        done = true;
        LOG.info("R222_CROSS_SPACE PASS screenshots={}", SCREENSHOTS.size());
        mc.stop();
    }

    private static void pollStaticOptics(Minecraft mc, long now) throws Exception {
        if (now - stepStarted > STEP_TIMEOUT_NS) {
            throw new IllegalStateException("Static sublevel optical probe timed out at " + step);
        }
        if (mc.level == null || mc.player == null || mc.getOverlay() != null) return;
        if (step == 1) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.fov().set(30);
            var server = Objects.requireNonNull(mc.getSingleplayerServer());
            pending =
                    CompletableFuture.runAsync(
                            () -> {
                                createOpticalSublevel(server);
                                placeOpticalEye(server, new Quaterniond());
                            },
                            server);
            enterStep(2, now);
            return;
        }
        if (!pending.isDone()) return;
        pending.join();
        var container = SubLevelContainer.getContainer(mc.level);
        if (!(container.getSubLevel(subId) instanceof ClientSubLevel clientSub)) return;
        var shared = SableSceneRegistry.sharedSpace(clientSub);
        if (shared == null) return;
        var camera = mc.gameRenderer.getMainCamera().getPosition();
        var orientation = clientSub.renderPose().orientation();
        if (opticalEye.distance(camera.x, camera.y, camera.z) > 1e-3
                || Math.abs(orientation.dot(targetOrientation)) < 0.999999
                || !mc.level.getBlockState(opticalPlotCenter).is(Blocks.CYAN_STAINED_GLASS)
                || !mc.level
                        .getBlockState(new BlockPos(0, 73, -18))
                        .is(Blocks.PINK_STAINED_GLASS)) {
            frames = 0;
            OPTICAL_POSES.clear();
            OPTICAL_ENTITY_COUNTS.clear();
            return;
        }
        String label = step == 2 ? "sublevel-optics-aligned" : "sublevel-optics-tilted";
        ++frames;
        if (frames >= 64 && frames <= 96) {
            OPTICAL_POSES.add(shared.space().transform(new Matrix4d()).get(new double[16]));
            var currentCounts = new LinkedHashMap<String, Integer>();
            for (Entity entity : mc.level.entitiesForRendering()) {
                if (!(entity instanceof Player)) {
                    String type = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
                    currentCounts.merge(type, 1, Integer::sum);
                }
            }
            currentCounts.forEach(
                    (type, count) -> OPTICAL_ENTITY_COUNTS.merge(type, count, Math::max));
        }
        if (frames == 72) {
            for (String pass : List.of("nrd", "world")) {
                Files.writeString(
                        mc.gameDirectory.toPath().resolve("radiance-" + pass + "-capture.request"),
                        label);
            }
        }
        if (frames < 105) return;
        snap(mc, label + ".png");
        EVIDENCE.put(
                label,
                Map.of(
                        "camera",
                        List.of(camera.x, camera.y, camera.z),
                        "orientation",
                        List.of(orientation.x(), orientation.y(), orientation.z(), orientation.w()),
                        "frames",
                        frames,
                        "publishedPoseSamples",
                        List.copyOf(OPTICAL_POSES),
                        "nonPlayerEntityCountPeaks",
                        Map.copyOf(OPTICAL_ENTITY_COUNTS),
                        "nonPlayerEntitiesRemoved",
                        OPTICAL_WITHOUT_ENTITIES,
                        "projectionSlider",
                        mc.options.fov().get()));
        if (step == 3) {
            finish(mc);
        } else {
            var server = Objects.requireNonNull(mc.getSingleplayerServer());
            pending =
                    CompletableFuture.runAsync(
                            () ->
                                    placeOpticalEye(
                                            server, new Quaterniond().rotateXYZ(0.38, 0.68, -0.24)),
                            server);
            enterStep(3, now);
        }
    }

    private static void createOpticalSublevel(MinecraftServer server) {
        for (String command :
                List.of(
                        "forceload add -16 -32 15 15",
                        "gamerule doDaylightCycle false",
                        "gamerule doWeatherCycle false",
                        "weather clear",
                        "time set noon",
                        "gamemode spectator @a",
                        "fill -12 64 -18 12 83 -18 pink_stained_glass",
                        "fill -12 64 -24 12 83 -24 white_concrete",
                        "fill 0 64 -24 0 83 -24 black_concrete")) {
            runCommand(server, command);
        }
        var world = server.overworld();
        if (OPTICAL_WITHOUT_ENTITIES) {
            runCommand(server, "gamerule doMobSpawning false");
            var entities = new ArrayList<Entity>();
            for (Entity entity : world.getAllEntities()) {
                if (!(entity instanceof Player)) entities.add(entity);
            }
            entities.forEach(Entity::discard);
        }
        var center = new BlockPos(0, 73, 0);
        var blocks = new ArrayList<BlockPos>();
        for (BlockPos position : BlockPos.betweenClosed(-2, 71, 0, 2, 75, 0)) {
            blocks.add(position.immutable());
            world.setBlock(
                    position,
                    (position.equals(center)
                                    ? Blocks.CYAN_STAINED_GLASS
                                    : Blocks.LIGHT_BLUE_STAINED_GLASS)
                            .defaultBlockState(),
                    3);
        }
        var container = SubLevelContainer.getContainer(world);
        container.physicsSystem().setPaused(true);
        serverSub =
                SubLevelAssemblyHelper.assembleBlocks(
                        world, center, blocks, new BoundingBox3i(-2, 71, 0, 2, 75, 0));
        subId = serverSub.getUniqueId();
        var box = serverSub.getPlot().getBoundingBox();
        for (BlockPos position :
                BlockPos.betweenClosed(
                        box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (world.getBlockState(position).is(Blocks.CYAN_STAINED_GLASS)) {
                opticalPlotCenter = position.immutable();
                break;
            }
        }
        require(opticalPlotCenter != null, "Camera medium was not published to the sublevel plot");
    }

    private static void placeOpticalEye(MinecraftServer server, Quaterniond orientation) {
        targetOrientation = orientation;
        poseSubLevel(server.overworld(), new Vector3d(0.5, 73.5, 0.5), orientation);
        opticalEye =
                serverSub
                        .logicalPose()
                        .transformPosition(
                                new Vector3d(
                                        opticalPlotCenter.getX() + 0.5,
                                        opticalPlotCenter.getY() + 0.5,
                                        opticalPlotCenter.getZ() + 0.5));
        var player = server.getPlayerList().getPlayers().getFirst();
        runCommand(
                server,
                String.format(
                        Locale.ROOT,
                        "tp @a %.9f %.9f %.9f 180 0",
                        opticalEye.x,
                        opticalEye.y - player.getEyeHeight(),
                        opticalEye.z));
    }

    private static void enterStep(int next, long now) {
        step = next;
        frames = 0;
        OPTICAL_POSES.clear();
        OPTICAL_ENTITY_COUNTS.clear();
        stepStarted = now;
        nextWaitLog = now + WAIT_LOG_INTERVAL_NS;
        LOG.info("R222_STEP enter={}", next);
    }

    private static Map<String, Object> waitState(Minecraft mc, ClientSubLevel clientSub) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("step", step);
        state.put("frames", frames);
        state.put("level", mc.level != null);
        state.put("player", mc.player != null);
        state.put("overlay", mc.getOverlay() != null);
        state.put("nativeRebuild", Pipeline.isNativeRebuildActive());
        state.put("pending", pending != null && !pending.isDone());
        state.put("clientSub", clientSub != null);
        state.put(
                "sharedSpace",
                clientSub != null && SableSceneRegistry.sharedSpace(clientSub) != null);
        state.put("stand", mc.level != null && standId >= 0 && mc.level.getEntity(standId) != null);
        state.put(
                "zombie",
                mc.level != null && zombieId >= 0 && mc.level.getEntity(zombieId) != null);
        state.put(
                "shaftBe",
                mc.level != null
                        && plotShaftPos != null
                        && mc.level.getBlockEntity(plotShaftPos) != null);
        state.put(
                "cogBe",
                mc.level != null
                        && plotCogPos != null
                        && mc.level.getBlockEntity(plotCogPos) != null);
        state.put("knot", mc.level != null && knotId >= 0 && mc.level.getEntity(knotId) != null);
        state.put("pig", mc.level != null && pigId >= 0 && mc.level.getEntity(pigId) != null);
        state.put(
                "orientationDot",
                clientSub == null
                        ? null
                        : Math.abs(clientSub.renderPose().orientation().dot(targetOrientation)));
        state.put("flywheelPresent", FlywheelHandoffs.counters()[7]);
        return state;
    }

    private static void renderLines(RenderLevelStageEvent event) {
        if (!ENABLED
                || !emitLines
                || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        var mc = Minecraft.getInstance();
        var buffers = mc.renderBuffers().bufferSource();
        var cameraPos = event.getCamera().getPosition();

        // 0° unrolled vertical directional strip vs 45° axially-rolled around +Y on unobstructed
        // open ground.
        drawDirectionalStrip(buffers, cameraPos, 2.2, 70.5, 4.5, 0.0f, 255, 140, 20);
        drawDirectionalStrip(buffers, cameraPos, 3.0, 70.5, 4.5, 45.0f, 20, 220, 255);
    }

    private static void drawDirectionalStrip(
            net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers,
            net.minecraft.world.phys.Vec3 cameraPos,
            double x,
            double y,
            double z,
            float rollDeg,
            int r,
            int g,
            int b) {
        var layer = RenderType.debugLineStrip(6.0);
        VertexConsumer out = buffers.getBuffer(layer);
        PoseStack pose = new PoseStack();
        pose.translate(x - cameraPos.x, y - cameraPos.y, z - cameraPos.z);
        if (rollDeg != 0.0f) {
            pose.mulPose(new Matrix4f().rotateY((float) Math.toRadians(rollDeg)));
        }
        emitVerticalVertex(out, pose.last(), 0.0f, r, g, b);
        emitVerticalVertex(out, pose.last(), 2.2f, r, g, b);
        buffers.endBatch(layer);
    }

    private static void emitVerticalVertex(
            VertexConsumer out, PoseStack.Pose entry, float y, int r, int g, int b) {
        out.addVertex(entry, 0.0f, y, 0.0f)
                .setColor(r, g, b, 255)
                .setNormal(entry, 0.0f, 1.0f, 0.0f);
        if (out instanceof LineSectionReference ref) {
            ref.sectionReference(entry, 1.0f, 0.0f, 0.0f);
        }
    }

    private static void setupSceneA(MinecraftServer server) {
        server.setDifficulty(net.minecraft.world.Difficulty.EASY, true);
        for (String command :
                List.of(
                        "difficulty easy",
                        "gamerule doMobSpawning false",
                        "gamerule doDaylightCycle false",
                        "gamerule doWeatherCycle false",
                        "gamerule randomTickSpeed 0",
                        "time set 6000",
                        "weather clear",
                        "kill @e[type=!minecraft:player]",
                        "gamemode spectator @a",
                        "fill -16 69 -16 16 69 16 minecraft:stone",
                        "fill -16 70 -16 16 86 16 minecraft:air",
                        "tp @a 0.5 76.0 13.5 facing 0.0 72.0 0.5")) {
            runCommand(server, command);
        }

        ServerLevel world = server.overworld();
        // Overworld mirror cluster: x = -7..-2
        for (int x = -7; x <= -2; x++) {
            world.setBlock(new BlockPos(x, 70, 0), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        }
        placeMirrorCluster(world, -7, 71, 0);

        // Sublevel source blocks: x = 2..7, y = 70..71, z = -1..2
        List<BlockPos> assembled = new ArrayList<>();
        for (int x = 2; x <= 7; x++) {
            for (int z = -1; z <= 2; z++) {
                BlockPos pad = new BlockPos(x, 70, z);
                world.setBlock(pad, Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                assembled.add(pad);
            }
        }
        placeMirrorCluster(world, 2, 71, 0);
        world.setBlock(new BlockPos(2, 71, 1), Blocks.OAK_PLANKS.defaultBlockState(), 3);
        world.setBlock(new BlockPos(5, 71, 1), Blocks.OAK_FENCE.defaultBlockState(), 3);
        for (int x = 2; x <= 7; x++) {
            assembled.add(new BlockPos(x, 71, 0));
        }
        assembled.add(new BlockPos(2, 71, 1));
        assembled.add(new BlockPos(5, 71, 1));

        var container = SubLevelContainer.getContainer(world);
        container.physicsSystem().setPaused(true);
        serverSub =
                SubLevelAssemblyHelper.assembleBlocks(
                        world,
                        new BlockPos(4, 70, 0),
                        assembled,
                        new BoundingBox3i(2, 70, -1, 7, 72, 2));
        subId = serverSub.getUniqueId();
        locatePlotBlocks(world);
        configureBanner(world, plotBannerPos);
        configureSpawner(world, plotSpawnerPos);
        configureMotor(world, plotMotorPos, 64);

        poseSubLevel(world, BASE_WORLD_POS, new Quaterniond());

        // Deck Zombie in overworld coordinates riding on top of deck (rotatesModel = false).
        deckLocalPoint =
                new Vector3d(
                        plotFencePos.getX() + 1.5, plotFencePos.getY(), plotFencePos.getZ() + 0.5);
        Vector3d zombieWorld =
                serverSub.logicalPose().transformPosition(new Vector3d(deckLocalPoint));
        serverDeckZombie = Objects.requireNonNull(EntityType.ZOMBIE.create(world));
        serverDeckZombie.setPos(zombieWorld.x, zombieWorld.y, zombieWorld.z);
        serverDeckZombie.setNoAi(true);
        serverDeckZombie.setNoGravity(true);
        serverDeckZombie.setPersistenceRequired();
        serverDeckZombie.setCustomName(Component.literal("DeckZombie"));
        serverDeckZombie.setCustomNameVisible(true);
        equipDiamondArmor(serverDeckZombie);
        world.addFreshEntity(serverDeckZombie);
        zombieId = serverDeckZombie.getId();
        require(
                Sable.HELPER.getContaining(serverDeckZombie) == null,
                "Deck Zombie must reside outside the plot in world coordinates");
    }

    private static void spawnSubLevelEntities(ServerLevel world) {
        standPlotPos =
                new Vector3d(
                        plotFencePos.getX() - 1.5, plotFencePos.getY(), plotFencePos.getZ() + 0.5);
        ArmorStand stand = Objects.requireNonNull(EntityType.ARMOR_STAND.create(world));
        stand.setPos(standPlotPos.x, standPlotPos.y, standPlotPos.z);
        stand.setNoGravity(true);
        stand.setCustomName(Component.literal("ContainedStand"));
        stand.setCustomNameVisible(true);
        equipDiamondArmor(stand);
        world.addFreshEntity(stand);
        standId = stand.getId();
        require(
                Sable.HELPER.getContaining(stand) == serverSub,
                "ArmorStand must remain contained in the assembled sublevel");

        serverKnot = LeashFenceKnotEntity.getOrCreateKnot(world, plotFencePos);
        knotId = serverKnot.getId();
    }

    private static void placeMirrorCluster(ServerLevel world, int startX, int y, int z) {
        BlockPos chestPos = new BlockPos(startX, y, z);
        world.setBlock(
                chestPos,
                Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH),
                3);

        BlockPos bannerPos = new BlockPos(startX + 1, y, z);
        world.setBlock(bannerPos, Blocks.RED_BANNER.defaultBlockState(), 3);
        configureBanner(world, bannerPos);

        BlockPos spawnerPos = new BlockPos(startX + 2, y, z);
        world.setBlock(spawnerPos, Blocks.SPAWNER.defaultBlockState(), 3);
        configureSpawner(world, spawnerPos);

        BlockPos motorPos = new BlockPos(startX + 3, y, z);
        world.setBlock(
                motorPos,
                AllBlocks.CREATIVE_MOTOR
                        .getDefaultState()
                        .setValue(DirectionalKineticBlock.FACING, Direction.EAST),
                3);
        configureMotor(world, motorPos, 64);

        world.setBlock(
                new BlockPos(startX + 4, y, z),
                AllBlocks.SHAFT
                        .getDefaultState()
                        .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X),
                3);
        world.setBlock(
                new BlockPos(startX + 5, y, z),
                AllBlocks.COGWHEEL
                        .getDefaultState()
                        .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X),
                3);
    }

    private static void locatePlotBlocks(ServerLevel world) {
        var box = serverSub.getPlot().getBoundingBox();
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            var block = world.getBlockState(pos).getBlock();
            BlockPos copy = pos.immutable();
            if (block == Blocks.CHEST) plotChestPos = copy;
            else if (block == Blocks.RED_BANNER) plotBannerPos = copy;
            else if (block == Blocks.SPAWNER) plotSpawnerPos = copy;
            else if (block == AllBlocks.CREATIVE_MOTOR.get()) plotMotorPos = copy;
            else if (block == AllBlocks.SHAFT.get()) plotShaftPos = copy;
            else if (block == AllBlocks.COGWHEEL.get()) plotCogPos = copy;
            else if (block == Blocks.OAK_PLANKS) plotPlanksPos = copy;
            else if (block == Blocks.OAK_FENCE) plotFencePos = copy;
        }
        require(
                plotChestPos != null
                        && plotBannerPos != null
                        && plotSpawnerPos != null
                        && plotMotorPos != null
                        && plotShaftPos != null
                        && plotCogPos != null
                        && plotPlanksPos != null
                        && plotFencePos != null,
                "All 8 assembled plot blocks must be located");
    }

    private static void configureBanner(ServerLevel world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof BannerBlockEntity banner) {
            var patterns = world.registryAccess().registryOrThrow(Registries.BANNER_PATTERN);
            var layers =
                    new BannerPatternLayers.Builder()
                            .add(patterns.getHolderOrThrow(BannerPatterns.CROSS), DyeColor.YELLOW)
                            .add(patterns.getHolderOrThrow(BannerPatterns.BORDER), DyeColor.WHITE)
                            .build();
            banner.applyComponents(
                    DataComponentMap.builder().set(DataComponents.BANNER_PATTERNS, layers).build(),
                    DataComponentPatch.EMPTY);
            banner.setChanged();
            world.sendBlockUpdated(pos, banner.getBlockState(), banner.getBlockState(), 3);
        }
    }

    private static void configureSpawner(ServerLevel world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
            spawner.setEntityId(EntityType.SKELETON, world.random);
            spawner.setChanged();
            world.sendBlockUpdated(pos, spawner.getBlockState(), spawner.getBlockState(), 3);
        }
    }

    private static void configureMotor(ServerLevel world, BlockPos pos, int speed) {
        if (world.getBlockEntity(pos) instanceof CreativeMotorBlockEntity motor) {
            motor.generatedSpeed.setValue(speed);
            motor.sendData();
        }
    }

    private static void equipDiamondArmor(net.minecraft.world.entity.LivingEntity entity) {
        entity.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        entity.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        entity.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        entity.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
    }

    private static void poseSubLevel(ServerLevel world, Vector3d pos, Quaterniond orientation) {
        var physics = SubLevelContainer.getContainer(world).physicsSystem();
        physics.getPipeline().teleport(serverSub, pos, orientation);
        physics.updatePose(serverSub);
        serverSub.logicalPose().position().set(pos);
        serverSub.logicalPose().orientation().set(orientation);
    }

    private static void poseSubLevelAndDeck(
            ServerLevel world, Vector3d pos, Quaterniond orientation) {
        poseSubLevel(world, pos, orientation);
        if (serverDeckZombie != null) {
            Vector3d worldDeck =
                    serverSub.logicalPose().transformPosition(new Vector3d(deckLocalPoint));
            serverDeckZombie.teleportTo(worldDeck.x, worldDeck.y, worldDeck.z);
            serverDeckZombie.setOldPosAndRot();
        }
    }

    private static void setupSceneB(MinecraftServer server) {
        runCommand(server, "tp @a 4.5 74.5 8.5 facing 4.5 72.2 0.5");
        ServerLevel world = server.overworld();
        LeashFenceKnotEntity knot = Objects.requireNonNull(serverKnot);

        Pig pig = Objects.requireNonNull(EntityType.PIG.create(world));
        pig.setPos(5.8, 70.0, 3.8);
        pig.setNoAi(true);
        pig.setNoGravity(true);
        pig.setCustomName(Component.literal("LeashedPig"));
        pig.setCustomNameVisible(true);
        world.addFreshEntity(pig);
        pig.setLeashedTo(knot, true);
        pigId = pig.getId();
    }

    private static void setupSceneC(MinecraftServer server) {
        server.setDifficulty(net.minecraft.world.Difficulty.EASY, true);
        runCommand(server, "difficulty easy");
        runCommand(server, "fill -2 70 6 2 73 6 minecraft:stone");
        runCommand(server, "kill @e[tag=r222_wall_guard]");
        runCommand(server, "team remove r222_aqua");
        runCommand(server, "team add r222_aqua");
        runCommand(server, "team modify r222_aqua color aqua");
        ServerLevel world = server.overworld();
        var wallGuard = Objects.requireNonNull(EntityType.SKELETON.create(world));
        wallGuard.setPos(0.5, 70.0, 2.0);
        wallGuard.setNoAi(true);
        wallGuard.setNoGravity(true);
        wallGuard.setPersistenceRequired();
        wallGuard.setInvulnerable(true);
        wallGuard.setGlowingTag(true);
        wallGuard.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        wallGuard.setCustomName(Component.literal("AquaWallGuard"));
        wallGuard.setCustomNameVisible(true);
        wallGuard.addTag("r222_wall_guard");
        world.addFreshEntity(wallGuard);
        runCommand(server, "team join r222_aqua " + wallGuard.getStringUUID());
        runCommand(server, "tp @a 0.5 71.5 11.5 facing 0.5 71.5 2.0");
    }

    private static void keepDeckTracking(Minecraft mc, ClientSubLevel clientSub) {
        if (mc.level != null && clientSub != null && zombieId >= 0) {
            if (mc.level.getEntity(zombieId) instanceof EntityMovementExtension extension) {
                extension.sable$setTrackingSubLevel(clientSub);
            }
        }
    }

    private static void applyCracks(Minecraft mc, int stage) {
        mc.levelRenderer.destroyBlockProgress(CRACK_ID_CHEST, plotChestPos, stage);
        mc.levelRenderer.destroyBlockProgress(CRACK_ID_COG, plotCogPos, stage);
        mc.levelRenderer.destroyBlockProgress(CRACK_ID_PLANKS, plotPlanksPos, stage);
    }

    private static void requestCrackReadback(Minecraft mc, String state)
            throws java.io.IOException {
        Files.writeString(
                mc.gameDirectory.toPath().resolve("radiance-nrd-capture.request"),
                state + "\n",
                java.nio.file.StandardOpenOption.CREATE_NEW);
    }

    private static Quaterniond eulerTilt(double yawDeg, double pitchDeg, double rollDeg) {
        return new Quaterniond()
                .rotateY(Math.toRadians(yawDeg))
                .rotateX(Math.toRadians(pitchDeg))
                .rotateZ(Math.toRadians(rollDeg))
                .normalize();
    }

    private static boolean orientationSynced(ClientSubLevel clientSub, Quaterniond expected) {
        var actual = clientSub.renderPose().orientation();
        return Math.abs(actual.dot(expected)) > 0.99;
    }

    private static void runCommand(MinecraftServer server, String command) {
        server.getCommands()
                .performPrefixedCommand(
                        server.createCommandSourceStack().withPermission(4).withSuppressedOutput(),
                        command);
    }

    private static void snap(Minecraft mc, String name) throws ReflectiveOperationException {
        Method screenshot =
                Class.forName("com.radiance.audit.EntityTakeoverProbe")
                        .getDeclaredMethod("screenshot", Minecraft.class, String.class);
        screenshot.setAccessible(true);
        screenshot.invoke(null, mc, name);
        SCREENSHOTS.add(name);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void writeEvidence() {
        try {
            Path output =
                    Path.of(System.getProperty("validation.result", "."), "r222-cross-space.json");
            Files.createDirectories(output.getParent());
            Files.writeString(
                    output, new GsonBuilder().setPrettyPrinting().create().toJson(EVIDENCE) + "\n");
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }
}
