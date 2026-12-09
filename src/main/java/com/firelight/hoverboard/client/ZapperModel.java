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
 * Jinx's zapper: a long paint-splattered barrel with brass bands and a rail, a diamond-lattice collar, a dark cowl
 * with spikes over the breech, and a leather-wrapped grip. The barrel points along -x in model space.
 */
public class ZapperModel extends Model {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(FirelightHoverboard.MODID, "zapper"), "main");
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            FirelightHoverboard.MODID, "textures/entity/zapper.png");

    private static final int FULL_BRIGHT = 0xF000F0;

    private final ModelPart body;
    private final ModelPart glow;

    public ZapperModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.body = root.getChild("body");
        this.glow = root.getChild("glow");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-26f, -3f, -3f, 20f, 6f, 6f)
                .texOffs(52, 0).addBox(-26f, -4f, -2f, 20f, 1f, 4f)
                .texOffs(100, 0).addBox(-26f, 3f, -2f, 20f, 1f, 4f)
                .texOffs(148, 0).addBox(-26f, -2f, -4f, 20f, 4f, 1f)
                .texOffs(190, 0).addBox(-26f, -2f, 3f, 20f, 4f, 1f)
                .texOffs(232, 0).addBox(-28f, -5f, -4f, 3f, 10f, 8f)
                .texOffs(0, 18).addBox(-28.5f, -2f, -2f, 1f, 4f, 4f)
                .texOffs(10, 18).addBox(-17f, -5f, -4f, 2f, 10f, 8f)
                .texOffs(30, 18).addBox(-12f, -6f, -5f, 7f, 12f, 10f)
                .texOffs(64, 18).addBox(-13f, -5f, -4f, 1f, 10f, 8f)
                .texOffs(82, 18).addBox(-5f, -5f, -4f, 1f, 10f, 8f)
                .texOffs(100, 18).addBox(-4f, -7f, -5f, 10f, 12f, 10f)
                .texOffs(140, 18).addBox(-2f, -9f, -4f, 6f, 2f, 8f)
                .texOffs(168, 18).addBox(6f, -5f, -4f, 2f, 10f, 8f)
                .texOffs(188, 18).addBox(-1f, -11f, -1f, 2f, 2f, 2f)
                .texOffs(196, 18).addBox(1.5f, -10.5f, -3.5f, 2f, 2f, 2f)
                .texOffs(204, 18).addBox(5f, -9f, -1f, 4f, 2f, 2f)
                .texOffs(216, 18).addBox(4f, -8f, -1.5f, 2f, 3f, 3f)
                .texOffs(0, 40).addBox(-24f, -7f, -1f, 20f, 1f, 2f)
                .texOffs(44, 40).addBox(-20f, -6f, -1f, 2f, 3f, 2f)
                .texOffs(52, 40).addBox(-8f, -6f, -1f, 2f, 2f, 2f)
                .texOffs(60, 40).addBox(-7f, 5f, -1f, 1f, 5f, 2f)
                .texOffs(66, 40).addBox(-1f, 5f, -1f, 1f, 5f, 2f)
                .texOffs(72, 40).addBox(-7f, 10f, -1f, 7f, 1f, 2f)
                .texOffs(90, 40).addBox(-4f, 5f, -0.5f, 1f, 3f, 1f),
                PartPose.ZERO);
        PartDefinition glow = root.addOrReplaceChild("glow", CubeListBuilder.create()
                .texOffs(214, 40).addBox(-28.7f, -1.5f, -1.5f, 1f, 3f, 3f)
                .texOffs(222, 40).addBox(-9f, -2f, -5.3f, 3f, 2f, 1f)
                .texOffs(230, 40).addBox(-9f, -2f, 4.3f, 3f, 2f, 1f),
                PartPose.ZERO);
        PartDefinition grip = body.addOrReplaceChild("grip", CubeListBuilder.create()
                .texOffs(94, 40).addBox(-2.5f, 0f, -2.5f, 5f, 13f, 5f)
                .texOffs(114, 40).addBox(-3f, 1f, -3f, 6f, 3f, 6f)
                .texOffs(138, 40).addBox(-3f, 5f, -3f, 6f, 3f, 6f)
                .texOffs(162, 40).addBox(-3f, 9f, -3f, 6f, 3f, 6f)
                .texOffs(186, 40).addBox(-3.5f, 13f, -3.5f, 7f, 2f, 7f),
                PartPose.offsetAndRotation(3f, 5f, 0f, 0f, 0f, -0.28f));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        body.render(pose, buffer, light, overlay, color); // includes the grip, which hangs off the body
        glow.render(pose, buffer, FULL_BRIGHT, overlay, color);
    }
}
