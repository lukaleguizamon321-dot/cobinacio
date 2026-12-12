package com.mutantraisedead.crab;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * GUARDADO, SIN USAR (animaciones en pausa desde v1.24.1; para volver a usarlas ver LEEME.md, seccion v1.24.1).
 * Modelo del jefe de carbon (Coal Crab Titan), hecho en Blockbench ("cambios del boss carbon.bbmodel"):
 * caparazon de cubos de carbon, ojos rojos, 4 patas con muslo / antepierna / pie y 2 pinzas con brazo y mano.
 * Cada pieza gira desde su articulacion y arrastra a las que cuelgan de ella (el muslo mueve la antepierna y el pie).
 *
 * La geometria esta en CoalBossRigData (se genera desde el modelo de Blockbench) y las poses de cada accion
 * (caminar, aparecer, embestida, llamarada, aturdido, muerte) se calculan en CoalBossPose.
 * Los angulos estan en los mismos ejes que en Blockbench (Y arriba, el frente es -Z). El renderer lo agranda con SCALE.
 */
public class CoalCrabBossRigModel extends EntityModel<CoalCrabBossEntity> {
    private static final float UNIT = 1.0F / 16.0F;
    private static final float FLOOR = 1.501F;

    private static final CoalBossRig.Part[] PARTS = CoalBossRig.load(CoalBossRigData.DATA);

    private final CoalBossPose pose = new CoalBossPose();

    @Override
    public void setupAnim(CoalCrabBossEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float frac = ageInTicks - (int) ageInTicks;
        boolean dying = entity.isDeadOrDying();
        int action = dying ? CoalBossPose.ACTION_IDLE : entity.getAction();
        float t = entity.clientActionTicks + frac;
        float walk = dying ? 0.0F : Mth.clamp(limbSwingAmount * 1.8F, 0.0F, 1.0F);
        boolean hurt = !dying && entity.hurtTime > 0;
        float death = dying ? entity.deathTime + frac : -1.0F;
        pose.compute(action, t, limbSwing, walk, ageInTicks, hurt, death);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        poseStack.pushPose();
        // En el modelo de Minecraft Y apunta hacia abajo, asi que "subir" es restar.
        poseStack.translate(0.0F, -pose.dy, 0.0F);
        renderPart(0, poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        poseStack.popPose();
    }

    private void renderPart(int i, PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        CoalBossRig.Part part = PARTS[i];
        poseStack.pushPose();

        float pvx = -part.px * UNIT;
        float pvy = FLOOR - part.py * UNIT;
        float pvz = part.pz * UNIT;
        poseStack.translate(pvx, pvy, pvz);
        poseStack.mulPose(new Quaternionf().rotationZYX(pose.rz[i], -pose.ry[i], -pose.rx[i]));
        poseStack.translate(-pvx, -pvy, -pvz);

        Matrix4f matrix = poseStack.last().pose();
        Matrix3f normal = poseStack.last().normal();
        for (CoalBossRig.Quad q : part.quads) {
            float nx = -q.nx;
            float ny = -q.ny;
            float nz = q.nz;
            for (int k = 0; k < 4; k++) {
                int o = k * 5;
                buffer.vertex(matrix, -q.v[o] * UNIT, FLOOR - q.v[o + 1] * UNIT, q.v[o + 2] * UNIT)
                        .color(red, green, blue, alpha)
                        .uv(q.v[o + 3], q.v[o + 4])
                        .overlayCoords(packedOverlay)
                        .uv2(packedLight)
                        .normal(normal, nx, ny, nz)
                        .endVertex();
            }
        }
        for (int child : part.children) {
            renderPart(child, poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        }
        poseStack.popPose();
    }
}
