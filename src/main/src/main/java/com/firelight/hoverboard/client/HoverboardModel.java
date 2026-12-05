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

/**
 * The hoverboard: a shield-shaped nose with a handle loop, diamond-plate deck panels, a glowing coil between two
 * clamp frames, and a turbine with a ring of lights at the back. Built from the show's design.
 */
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
        PartDefinition deck = root.addOrReplaceChild("deck", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2f, 0f, -18f, 4f, 3f, 2f)
                .texOffs(12, 0).addBox(-3f, 0f, -16f, 6f, 3f, 2f)
                .texOffs(28, 0).addBox(-4f, 0f, -14f, 8f, 3f, 5f)
                .texOffs(54, 0).addBox(-3f, -1f, -15f, 6f, 1f, 6f)
                .texOffs(78, 0).addBox(-3f, 3f, -18f, 6f, 1f, 2f)
                .texOffs(94, 0).addBox(-3.5f, 2f, -17f, 1f, 2f, 2f)
                .texOffs(100, 0).addBox(2.5f, 2f, -17f, 1f, 2f, 2f)
                .texOffs(106, 0).addBox(-3.5f, 0f, -9f, 7f, 2f, 6f)
                .texOffs(132, 0).addBox(-3.5f, 0f, 3f, 7f, 2f, 6f)
                .texOffs(158, 0).addBox(-4.5f, 0f, -3f, 9f, 3f, 1f)
                .texOffs(178, 0).addBox(-4.5f, 0f, 2f, 9f, 3f, 1f)
                .texOffs(198, 0).addBox(-5f, 0f, -3.5f, 1f, 3f, 2f)
                .texOffs(204, 0).addBox(4f, 0f, -3.5f, 1f, 3f, 2f)
                .texOffs(210, 0).addBox(-5f, 0f, 1.5f, 1f, 3f, 2f)
                .texOffs(216, 0).addBox(4f, 0f, 1.5f, 1f, 3f, 2f)
                .texOffs(222, 0).addBox(-4.5f, 1f, -2f, 1f, 1f, 4f)
                .texOffs(232, 0).addBox(3.5f, 1f, -2f, 1f, 1f, 4f)
                .texOffs(242, 0).addBox(-5.5f, 1f, -1f, 1f, 1f, 2f)
                .texOffs(248, 0).addBox(4.5f, 1f, -1f, 1f, 1f, 2f)
                .texOffs(0, 8).addBox(-1.5f, -1f, -1f, 3f, 1f, 2f)
                .texOffs(10, 8).addBox(-0.5f, -2f, -0.5f, 1f, 1f, 1f)
                .texOffs(14, 8).addBox(-3f, 3f, -2f, 6f, 1f, 4f)
                .texOffs(34, 8).addBox(-3f, 2f, -8f, 6f, 1f, 5f)
                .texOffs(56, 8).addBox(-3f, 2f, 3f, 6f, 1f, 5f)
                .texOffs(78, 8).addBox(-5f, 0f, 9f, 10f, 3f, 9f)
                .texOffs(116, 8).addBox(-4f, -1f, 10f, 8f, 1f, 1f)
                .texOffs(134, 8).addBox(-4f, -1f, 17f, 8f, 1f, 1f)
                .texOffs(152, 8).addBox(-4f, -1f, 11f, 1f, 1f, 6f)
                .texOffs(166, 8).addBox(3f, -1f, 11f, 1f, 1f, 6f)
                .texOffs(180, 8).addBox(-3f, -1f, 11f, 6f, 1f, 6f)
                .texOffs(204, 8).addBox(-4f, 0f, 18f, 2f, 2f, 1f)
                .texOffs(210, 8).addBox(-2f, 0f, 18f, 2f, 2f, 1f)
                .texOffs(216, 8).addBox(0f, 0f, 18f, 2f, 2f, 1f)
                .texOffs(222, 8).addBox(2f, 0f, 18f, 2f, 2f, 1f),
                PartPose.ZERO);
        PartDefinition glow = root.addOrReplaceChild("glow", CubeListBuilder.create()
                .texOffs(228, 8).addBox(-1f, -2f, -13f, 2f, 1f, 2f)
                .texOffs(236, 8).addBox(-4.5f, 1f, -13f, 1f, 1f, 3f)
                .texOffs(244, 8).addBox(3.5f, 1f, -13f, 1f, 1f, 3f)
                .texOffs(0, 20).addBox(-2f, 0f, -2f, 3f, 1f, 1f)
                .texOffs(8, 20).addBox(0f, 0f, -1f, 1f, 1f, 2f)
                .texOffs(14, 20).addBox(-1f, 0f, 1f, 3f, 1f, 1f)
                .texOffs(22, 20).addBox(-2f, 1f, -1f, 1f, 1f, 2f)
                .texOffs(28, 20).addBox(-1f, 1f, -1f, 2f, 1f, 2f)
                .texOffs(36, 20).addBox(-2f, 3f, -5f, 4f, 1f, 2f)
                .texOffs(48, 20).addBox(-2f, 3f, 3f, 4f, 1f, 2f)
                .texOffs(60, 20).addBox(-2.5f, -1.5f, 10f, 1f, 1f, 1f)
                .texOffs(64, 20).addBox(1.5f, -1.5f, 10f, 1f, 1f, 1f)
                .texOffs(68, 20).addBox(-2.5f, -1.5f, 17f, 1f, 1f, 1f)
                .texOffs(72, 20).addBox(1.5f, -1.5f, 17f, 1f, 1f, 1f)
                .texOffs(76, 20).addBox(-4f, -1.5f, 12f, 1f, 1f, 1f)
                .texOffs(80, 20).addBox(-4f, -1.5f, 15f, 1f, 1f, 1f)
                .texOffs(84, 20).addBox(3f, -1.5f, 12f, 1f, 1f, 1f)
                .texOffs(88, 20).addBox(3f, -1.5f, 15f, 1f, 1f, 1f)
                .texOffs(92, 20).addBox(-5.5f, 1f, 11f, 1f, 1f, 1f)
                .texOffs(96, 20).addBox(4.5f, 1f, 11f, 1f, 1f, 1f)
                .texOffs(100, 20).addBox(-5.5f, 1f, 13f, 1f, 1f, 1f)
                .texOffs(104, 20).addBox(4.5f, 1f, 13f, 1f, 1f, 1f)
                .texOffs(108, 20).addBox(-5.5f, 1f, 15f, 1f, 1f, 1f)
                .texOffs(112, 20).addBox(4.5f, 1f, 15f, 1f, 1f, 1f),
                PartPose.ZERO);
        PartDefinition fan = root.addOrReplaceChild("fan", CubeListBuilder.create()
                .texOffs(116, 20).addBox(-3f, 0f, -0.5f, 6f, 1f, 1f)
                .texOffs(130, 20).addBox(-0.5f, 0f, -3f, 1f, 1f, 6f)
                .texOffs(144, 20).addBox(-1f, -1f, -1f, 2f, 1f, 2f),
                PartPose.offsetAndRotation(0f, -2f, 14f, 0f, 0f, 0f));
        PartDefinition fan_d1 = fan.addOrReplaceChild("fan_d1", CubeListBuilder.create()
                .texOffs(152, 20).addBox(-3f, 0f, -0.5f, 6f, 1f, 1f),
                PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0.785f, 0f));
        PartDefinition fan_d2 = fan.addOrReplaceChild("fan_d2", CubeListBuilder.create()
                .texOffs(166, 20).addBox(-3f, 0f, -0.5f, 6f, 1f, 1f),
                PartPose.offsetAndRotation(0f, 0f, 0f, 0f, -0.785f, 0f));
        return LayerDefinition.create(mesh, 256, 256);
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
