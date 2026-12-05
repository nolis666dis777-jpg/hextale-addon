package com.firelight.hoverboard.client;

import com.firelight.hoverboard.FirelightHoverboard;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the 3D models for the hoverboard and Ekko's batsword (hand, inventory, ground, item frames). */
public class HoverboardItemRenderer extends BlockEntityWithoutLevelRenderer {
    private final EntityModelSet modelSet;
    private HoverboardModel board;
    private BatswordModel sword;

    public HoverboardItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
        super(dispatcher, modelSet);
        this.modelSet = modelSet;
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        this.board = null; // re-bake after resource reloads
        this.sword = null;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        if (stack.is(FirelightHoverboard.EKKO_BATSWORD.get())) {
            renderSword(pose, buffers, light, overlay);
        } else {
            renderBoard(pose, buffers, light, overlay);
        }
    }

    private void renderBoard(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (board == null) {
            board = new HoverboardModel(modelSet.bakeLayer(HoverboardModel.LAYER));
        }
        board.setFanAngle((Util.getMillis() % 1571L) / 250.0f); // slow constant spin

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.XP.rotationDegrees(90.0f)); // stand the board up, nose pointing up
        pose.scale(-0.5f, -0.5f, 0.5f);               // flip (entity models are upside down) and shrink to about 1 block
        VertexConsumer vc = buffers.getBuffer(board.renderType(HoverboardRenderer.TEXTURE));
        board.renderToBuffer(pose, vc, light, overlay, -1);
        pose.popPose();
    }

    private void renderSword(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (sword == null) {
            sword = new BatswordModel(modelSet.bakeLayer(BatswordModel.LAYER));
        }
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.ZP.rotationDegrees(-45.0f)); // blade on the diagonal, like a flat handheld item, so the vanilla hand transforms fit it
        pose.scale(-0.45f, -0.45f, 0.45f);     // flip (models are drawn upside down) and fit to about a block
        pose.translate(0.0, 9.5 / 16.0, 0.0);  // centre the blade-to-pommel length in the cell
        VertexConsumer vc = buffers.getBuffer(sword.renderType(BatswordModel.TEXTURE));
        sword.renderToBuffer(pose, vc, light, overlay, -1);
        pose.popPose();
    }
}
