package com.firelight.hoverboard.client;

import com.firelight.hoverboard.FirelightHoverboard;
import com.firelight.hoverboard.HoverboardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Voxel take on the show's board: plated deck, glowing coil, spinning turbine at the back, shield nose at the front. */
public class HoverboardModel extends EntityModel<HoverboardEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(FirelightHoverboard.MODID, "hoverboard"), "main");

    private static final int FULL_BRIGHT = 0xF000F0;

    private final ModelPart deck;
    private final ModelPart glow;
    private final ModelPart fan;

    public HoverboardModel(ModelPart root) {
        this.deck = root.getChild("deck");
        this.glow = root.getChild("glow");
        this.fan = root.getChild("fan");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("deck", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2f, 0f, -16f, 4f, 3f, 2f)
                .texOffs(12, 0).addBox(-3f, 0f, -14f, 6f, 3f, 5f)
                .texOffs(34, 0).addBox(-2f, -1f, -14f, 4f, 1f, 4f)
                .texOffs(50, 0).addBox(-2f, 3f, -16f, 4f, 1f, 2f)
                .texOffs(62, 0).addBox(-3f, 0f, -9f, 6f, 2f, 6f)
                .texOffs(86, 0).addBox(-3f, 0f, 3f, 6f, 2f, 6f)
                .texOffs(110, 0).addBox(-4f, 0f, -3f, 8f, 3f, 1f)
                .texOffs(0, 8).addBox(-4f, 0f, 2f, 8f, 3f, 1f)
                .texOffs(18, 8).addBox(-3f, 1f, -2f, 1f, 2f, 4f)
                .texOffs(28, 8).addBox(2f, 1f, -2f, 1f, 2f, 4f)
                .texOffs(38, 8).addBox(-1f, -1f, -2f, 2f, 1f, 4f)
                .texOffs(50, 8).addBox(-2f, 3f, -2f, 4f, 1f, 4f)
                .texOffs(66, 8).addBox(-4f, 0f, 9f, 8f, 4f, 7f)
                .texOffs(96, 8).addBox(-2f, -1f, 10f, 4f, 1f, 5f)
                .texOffs(0, 19).addBox(-4f, -1f, 9f, 8f, 1f, 1f)
                .texOffs(18, 19).addBox(-4f, -1f, 15f, 8f, 1f, 1f)
                .texOffs(36, 19).addBox(-4f, -1f, 10f, 1f, 1f, 5f)
                .texOffs(48, 19).addBox(3f, -1f, 10f, 1f, 1f, 5f),
                PartPose.ZERO);
        root.addOrReplaceChild("glow", CubeListBuilder.create()
                .texOffs(60, 19).addBox(-2f, 0f, -2f, 4f, 2f, 4f)
                .texOffs(76, 19).addBox(-1f, -2f, -13f, 2f, 1f, 2f)
                .texOffs(84, 19).addBox(-2f, 2f, -8f, 4f, 1f, 3f)
                .texOffs(98, 19).addBox(-2f, 2f, 5f, 4f, 1f, 3f)
                .texOffs(112, 19).addBox(-4f, 1f, -12f, 1f, 1f, 1f)
                .texOffs(116, 19).addBox(3f, 1f, -12f, 1f, 1f, 1f)
                .texOffs(120, 19).addBox(-5f, 1f, 10f, 1f, 1f, 1f)
                .texOffs(124, 19).addBox(-5f, 1f, 12f, 1f, 1f, 1f)
                .texOffs(0, 25).addBox(-5f, 1f, 14f, 1f, 1f, 1f)
                .texOffs(4, 25).addBox(4f, 1f, 10f, 1f, 1f, 1f)
                .texOffs(8, 25).addBox(4f, 1f, 12f, 1f, 1f, 1f)
                .texOffs(12, 25).addBox(4f, 1f, 14f, 1f, 1f, 1f),
                PartPose.ZERO);
        root.addOrReplaceChild("fan", CubeListBuilder.create()
                .texOffs(16, 25).addBox(-2f, 0f, -0.5f, 4f, 1f, 1f)
                .texOffs(26, 25).addBox(-0.5f, 0f, -2.5f, 1f, 1f, 5f)
                .texOffs(38, 25).addBox(-1f, -1f, -1f, 2f, 1f, 2f),
                PartPose.offset(0f, -2f, 12.5f));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Used by the item renderer, which has no entity to read the fan angle from. */
    public void setFanAngle(float angle) {
        this.fan.yRot = angle;
    }

    @Override
    public void setupAnim(HoverboardEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float partial = ageInTicks - entity.tickCount;
        this.fan.yRot = Mth.lerp(partial, entity.fanAnglePrev, entity.fanAngle);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        deck.render(pose, buffer, light, overlay, color);
        fan.render(pose, buffer, light, overlay, color);
        glow.render(pose, buffer, FULL_BRIGHT, overlay, color); // the glowing parts ignore world light
    }
}
