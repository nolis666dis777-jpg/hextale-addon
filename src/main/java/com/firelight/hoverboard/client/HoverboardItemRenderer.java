package com.firelight.hoverboard.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the 3D board model for the item (hand, inventory, ground, item frames). */
public class HoverboardItemRenderer extends BlockEntityWithoutLevelRenderer {
    private final EntityModelSet modelSet;
    private HoverboardModel model;

    public HoverboardItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
        super(dispatcher, modelSet);
        this.modelSet = modelSet;
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        this.model = null; // re-bake after resource reloads
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        if (model == null) {
            model = new HoverboardModel(modelSet.bakeLayer(HoverboardModel.LAYER));
        }
        model.setFanAngle((Util.getMillis() % 1571L) / 250.0f); // slow constant spin

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.XP.rotationDegrees(90.0f)); // stand the board up, nose pointing up
        pose.scale(-0.5f, -0.5f, 0.5f);               // flip (entity models are upside down) and shrink to about 1 block
        VertexConsumer vc = buffers.getBuffer(model.renderType(HoverboardRenderer.TEXTURE));
        model.renderToBuffer(pose, vc, light, overlay, -1);
        pose.popPose();
    }
}
