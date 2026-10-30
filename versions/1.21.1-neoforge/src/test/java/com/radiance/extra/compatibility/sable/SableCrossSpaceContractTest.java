package com.radiance.extra.compatibility.sable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.radiance.api.render.RenderSpace;
import com.radiance.extra.mixin.ExtraFamilyPreflight;
import com.radiance.render.contract.SourceAdmission;
import net.minecraft.core.BlockPos;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class SableCrossSpaceContractTest {

    @Test
    void blockTransformComposesTruePitchRollYawAndRecoversLocalBlockCoordinates() {
        Quaterniond orientation =
                new Quaterniond()
                        .rotateY(Math.toRadians(36.0))
                        .rotateX(Math.toRadians(22.0))
                        .rotateZ(Math.toRadians(18.0))
                        .normalize();
        Vector3d origin = new Vector3d(16.0, 64.0, -16.0);
        Vector3d rotationPoint = new Vector3d(18.5, 68.5, 4.5);
        Vector3d worldPos = new Vector3d(30.0, 72.0, -8.0);
        Matrix4d pose =
                new Matrix4d()
                        .translation(worldPos)
                        .rotate(orientation)
                        .translate(new Vector3d(origin).sub(rotationPoint));

        BlockPos targetBlock = new BlockPos(19, 69, 5);
        RenderSpace space = new RenderSpace();
        var transform = SableSubLevelBridge.computeBlockTransform(pose, origin, targetBlock, space);
        assertNotNull(transform);
        assertSame(space, transform.placement().space());

        Vector3d expectedWorldCenter =
                new Vector3d(
                                targetBlock.getX() + 0.5 - rotationPoint.x,
                                targetBlock.getY() + 0.5 - rotationPoint.y,
                                targetBlock.getZ() + 0.5 - rotationPoint.z)
                        .rotate(orientation)
                        .add(worldPos);
        assertEquals(0.0, expectedWorldCenter.distance(transform.worldBlockCenter()), 1.0e-5);

        // Verify the PoseStack transform passed into SheetedDecalTextureGenerator maps a local
        // corner [0.25, 0.75, 0.5] into shifted space and recovers it via
        // matrixStack.last().invert().
        Matrix4f blockPose =
                new Matrix4f(transform.localTransform())
                        .translate(
                                (float) (targetBlock.getX() - transform.rotationPoint().x),
                                (float) (targetBlock.getY() - transform.rotationPoint().y),
                                (float) (targetBlock.getZ() - transform.rotationPoint().z));
        org.joml.Vector3f shiftedCorner =
                blockPose.transformPosition(0.25f, 0.75f, 0.5f, new org.joml.Vector3f());
        org.joml.Vector3f recoveredCorner =
                new Matrix4f(blockPose)
                        .invert()
                        .transformPosition(shiftedCorner, new org.joml.Vector3f());
        assertEquals(0.25f, recoveredCorner.x, 1.0e-5f);
        assertEquals(0.75f, recoveredCorner.y, 1.0e-5f);
        assertEquals(0.5f, recoveredCorner.z, 1.0e-5f);

        space.close();
    }

    @Test
    void sablePreflightAdmitsEntitySubLevelRotationHelperDescriptor() {
        var verdict =
                ExtraFamilyPreflight.admitFamily(
                        "sable", ExtraFamilyPreflight.class.getClassLoader());
        assertEquals(
                SourceAdmission.Status.ADMITTED,
                verdict.status(),
                verdict.reason() + " " + verdict.evidence());
    }
}
