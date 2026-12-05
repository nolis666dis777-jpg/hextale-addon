package com.firelight.hoverboard.client;

import com.firelight.hoverboard.FirelightHoverboard;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Ekko's batsword: a broad glowing teal blade with a dark centre strip, a thick ringed collar with a side weight,
 * a wrapped handle and a glowing ring pommel.
 */
public class BatswordModel extends Model {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(FirelightHoverboard.MODID, "ekko_batsword"), "main");
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            FirelightHoverboard.MODID, "textures/entity/ekko_batsword.png");

    private static final int FULL_BRIGHT = 0xF000F0;

    private final ModelPart body;
    private final ModelPart glow;

    public BatswordModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.body = root.getChild("body");
        this.glow = root.getChild("glow");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-1f, -38f, -2.4f, 2f, 20f, 1f)
                .texOffs(30, 0).addBox(-1.5f, -28f, -2.6f, 3f, 3f, 1f)
                .texOffs(38, 0).addBox(-4.5f, -41f, -2.5f, 9f, 1f, 5f)
                .texOffs(66, 0).addBox(-5f, -16f, -3f, 10f, 3f, 6f)
                .texOffs(0, 28).addBox(-5f, -9f, -3f, 10f, 3f, 6f)
                .texOffs(32, 28).addBox(-5f, -13f, -3f, 3f, 4f, 6f)
                .texOffs(50, 28).addBox(2f, -13f, -3f, 3f, 4f, 6f)
                .texOffs(68, 28).addBox(-9f, -14f, -1.5f, 4f, 5f, 3f)
                .texOffs(82, 28).addBox(-9.5f, -15f, -2f, 5f, 1f, 4f)
                .texOffs(100, 28).addBox(-1f, -6f, -1f, 2f, 16f, 2f)
                .texOffs(108, 28).addBox(-1.5f, -4f, -1.5f, 3f, 2f, 3f)
                .texOffs(0, 46).addBox(-1.5f, 0f, -1.5f, 3f, 2f, 3f)
                .texOffs(12, 46).addBox(-1.5f, 4f, -1.5f, 3f, 2f, 3f)
                .texOffs(24, 46).addBox(-1.5f, 8f, -1.5f, 3f, 2f, 3f)
                .texOffs(36, 46).addBox(-1f, 10f, -1f, 2f, 1f, 2f),
                PartPose.ZERO);
        PartDefinition glow = root.addOrReplaceChild("glow", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4f, -40f, -2f, 8f, 24f, 4f)
                .texOffs(44, 46).addBox(-4f, 11f, -1f, 8f, 2f, 2f)
                .texOffs(64, 46).addBox(-4f, 19f, -1f, 8f, 2f, 2f)
                .texOffs(84, 46).addBox(-4f, 13f, -1f, 2f, 6f, 2f)
                .texOffs(92, 46).addBox(2f, 13f, -1f, 2f, 6f, 2f),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        body.render(pose, buffer, light, overlay, color);
        glow.render(pose, buffer, FULL_BRIGHT, overlay, color); // the glowing parts ignore world light
    }
}
