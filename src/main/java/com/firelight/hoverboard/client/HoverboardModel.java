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

/** Placeholder board: a flat deck with two glowing engine blocks underneath. */
public class HoverboardModel extends EntityModel<HoverboardEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(FirelightHoverboard.MODID, "hoverboard"), "main");

    private static final int FULL_BRIGHT = 0xF000F0;

    private final ModelPart deck;
    private final ModelPart glow;

    public HoverboardModel(ModelPart root) {
        this.deck = root.getChild("deck");
        this.glow = root.getChild("glow");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("deck",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4f, 0f, -11f, 8f, 2f, 22f),
                PartPose.ZERO);
        root.addOrReplaceChild("glow",
                CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-3f, 2f, -9f, 6f, 2f, 3f)
                        .texOffs(0, 26).addBox(-3f, 2f, 6f, 6f, 2f, 3f),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(HoverboardEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        deck.render(pose, buffer, light, overlay, color);
        glow.render(pose, buffer, FULL_BRIGHT, overlay, color); // the engines always glow
    }
}
