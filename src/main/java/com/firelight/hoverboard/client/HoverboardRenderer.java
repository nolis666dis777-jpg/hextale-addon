package com.firelight.hoverboard.client;

import com.firelight.hoverboard.FirelightHoverboard;
import com.firelight.hoverboard.HoverboardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class HoverboardRenderer extends EntityRenderer<HoverboardEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            FirelightHoverboard.MODID, "textures/entity/hoverboard.png");

    private final HoverboardModel model;

    public HoverboardRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new HoverboardModel(ctx.bakeLayer(HoverboardModel.LAYER));
        this.shadowRadius = 0.5f;
    }

    @Override
    public void render(HoverboardEntity entity, float entityYaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0.0, 0.25, 0.0); // model origin = top of the deck
        pose.mulPose(Axis.YP.rotationDegrees(180.0f - entityYaw));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, entity.bankPrev, entity.bank)));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.pitchPrev, entity.pitch)));
        pose.scale(-1.0f, -1.0f, 1.0f);
        model.setupAnim(entity, 0f, 0f, entity.tickCount + partialTick, 0f, 0f);
        VertexConsumer vc = buffers.getBuffer(model.renderType(TEXTURE));
        model.renderToBuffer(pose, vc, light, OverlayTexture.NO_OVERLAY, -1);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(HoverboardEntity entity) {
        return TEXTURE;
    }
}
