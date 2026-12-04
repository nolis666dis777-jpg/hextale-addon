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

/** Ekko's batsword: a glowing cyan blade, ringed guard, wrapped handle and a glowing ring pommel. */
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
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 0).addBox(-0.5f, -27f, -1.9f, 1f, 14f, 1f)
                .texOffs(20, 0).addBox(-3f, -31f, -2f, 6f, 1f, 4f)
                .texOffs(0, 21).addBox(-4f, -12f, -3f, 8f, 3f, 6f)
                .texOffs(36, 21).addBox(-7f, -11f, -1.5f, 3f, 4f, 3f)
                .texOffs(48, 21).addBox(-1f, -9f, -1f, 2f, 15f, 2f)
                .texOffs(0, 38).addBox(-1.5f, -7f, -1.5f, 3f, 2f, 3f)
                .texOffs(12, 38).addBox(-1.5f, -3f, -1.5f, 3f, 2f, 3f)
                .texOffs(24, 38).addBox(-1.5f, 1f, -1.5f, 3f, 2f, 3f)
                .texOffs(36, 38).addBox(-1f, 5f, -1f, 2f, 1f, 2f),
                PartPose.ZERO);
        root.addOrReplaceChild("glow", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.5f, -30f, -1.5f, 5f, 18f, 3f)
                .texOffs(28, 21).addBox(-1.5f, -11.5f, -3.3f, 3f, 2f, 1f)
                .texOffs(44, 38).addBox(-3f, 6f, -1f, 6f, 1f, 2f)
                .texOffs(0, 43).addBox(-3f, 11f, -1f, 6f, 1f, 2f)
                .texOffs(16, 43).addBox(-3f, 7f, -1f, 1f, 4f, 2f)
                .texOffs(22, 43).addBox(2f, 7f, -1f, 1f, 4f, 2f),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        body.render(pose, buffer, light, overlay, color);
        glow.render(pose, buffer, FULL_BRIGHT, overlay, color); // the glowing parts ignore world light
    }
}
