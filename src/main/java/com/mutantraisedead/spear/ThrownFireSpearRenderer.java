package com.mutantraisedead.spear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Dibuja la lanza (la que lanzaste, con sus encantamientos) con la punta apuntando hacia donde viaja. */
public class ThrownFireSpearRenderer extends EntityRenderer<ThrownFireSpearEntity> {
    private final ItemRenderer itemRenderer;

    public ThrownFireSpearRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownFireSpearEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    @Override
    public void render(ThrownFireSpearEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        ItemStack stack = entity.getStack();
        if (stack.isEmpty()) {
            return;
        }
        Vec3 velocity = entity.getDeltaMovement();
        double horizontal = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        float heading = (float) Math.toDegrees(Math.atan2(-velocity.z, velocity.x));
        float pitch = (float) Math.toDegrees(Math.atan2(velocity.y, horizontal));
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.15D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(heading));
        // el dibujo de la lanza tiene la punta a 45 grados (arriba a la derecha): se resta para que apunte justo hacia donde viaja
        poseStack.mulPose(Axis.ZP.rotationDegrees(pitch - 45.0F));
        poseStack.scale(2.2F, 2.2F, 2.2F);
        this.itemRenderer.renderStatic(stack, ItemDisplayContext.GROUND, 0xF000F0, OverlayTexture.NO_OVERLAY,
                poseStack, buffer, entity.level(), entity.getId());
        poseStack.popPose();
    }
}
