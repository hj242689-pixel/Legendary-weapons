package com.mythicarms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mythicarms.entity.RisingBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

public class RisingBlockRenderer extends EntityRenderer<RisingBlockEntity> {
    private final BlockRenderDispatcher blocks;

    public RisingBlockRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(RisingBlockEntity entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int light) {
        float t = Mth.clamp((entity.tickCount + partialTick) / RisingBlockEntity.LIFE, 0, 1);
        poseStack.pushPose();
        poseStack.translate(-0.5, Mth.sin(t * Mth.PI) * 0.7F, -0.5);
        blocks.renderSingleBlock(entity.getBlockState(), poseStack, buffer, light, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(RisingBlockEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
