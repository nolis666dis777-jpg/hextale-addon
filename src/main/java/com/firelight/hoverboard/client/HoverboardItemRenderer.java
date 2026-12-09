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
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the 3D models for the hoverboard and Ekko's batsword (hand, inventory, ground, item frames). */
public class HoverboardItemRenderer extends BlockEntityWithoutLevelRenderer {
    private final EntityModelSet modelSet;
    private HoverboardModel board;
    private BatswordModel sword;
    private ZapperModel zapper;

    public HoverboardItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
        super(dispatcher, modelSet);
        this.modelSet = modelSet;
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        this.board = null; // re-bake after resource reloads
        this.sword = null;
        this.zapper = null;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        if (stack.is(FirelightHoverboard.ZAPPER.get())) {
            renderZapper(context, pose, buffers, light, overlay);
        } else if (stack.is(FirelightHoverboard.EKKO_BATSWORD.get())) {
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

    private void renderZapper(ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (zapper == null) {
            zapper = new ZapperModel(modelSet.bakeLayer(ZapperModel.LAYER));
        }
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        float[] hold = ZapperPose.forContext(context);
        if (hold != null) { // in a hand: the live-tunable pose (mirrored for the left hand, as vanilla does)
            boolean left = ZapperPose.isLeft(context);
            pose.translate((left ? -hold[3] : hold[3]) / 16.0f, hold[4] / 16.0f, hold[5] / 16.0f);
            pose.mulPose(new org.joml.Quaternionf().rotationXYZ(
                    hold[0] * Mth.DEG_TO_RAD, (left ? -hold[1] : hold[1]) * Mth.DEG_TO_RAD, (left ? -hold[2] : hold[2]) * Mth.DEG_TO_RAD));
            pose.scale(hold[6], hold[6], hold[6]);
        }
        pose.mulPose(Axis.ZP.rotationDegrees(45.0f)); // barrel up and to the right, like a crossbow sprite, so the hand transforms fit
        pose.scale(-0.40f, -0.40f, 0.40f);            // flip (models are drawn upside down) and fit to a bit under a block
        pose.translate(9.1 / 16.0, -4.7 / 16.0, 0.0);  // centre the gun in the cell
        VertexConsumer vc = buffers.getBuffer(zapper.renderType(ZapperModel.TEXTURE));
        zapper.renderToBuffer(pose, vc, light, overlay, -1);
        pose.popPose();
    }

    private void renderSword(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (sword == null) {
            sword = new BatswordModel(modelSet.bakeLayer(BatswordModel.LAYER));
        }
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.ZP.rotationDegrees(-45.0f)); // blade on the diagonal, like a flat handheld item, so the vanilla hand transforms fit it
        pose.scale(-0.5f, -0.5f, 0.5f);     // flip (models are drawn upside down) and fit to about a block
        pose.translate(0.0, 10.0 / 16.0, 0.0);  // centre the blade-to-pommel length in the cell
        VertexConsumer vc = buffers.getBuffer(sword.renderType(BatswordModel.TEXTURE));
        sword.renderToBuffer(pose, vc, light, overlay, -1);
        pose.popPose();
    }
}
