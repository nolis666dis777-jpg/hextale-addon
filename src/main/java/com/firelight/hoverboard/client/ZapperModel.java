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
                .texOffs(0, 0).addBox(-30f, -4f, -4f, 24f, 8f, 8f)
                .texOffs(64, 0).addBox(-30f, -5f, -3f, 24f, 1f, 6f)
                .texOffs(124, 0).addBox(-30f, 4f, -3f, 24f, 1f, 6f)
                .texOffs(184, 0).addBox(-30f, -3f, -5f, 24f, 6f, 1f)
                .texOffs(0, 16).addBox(-30f, -3f, 4f, 24f, 6f, 1f)
                .texOffs(50, 16).addBox(-32f, -6f, -5f, 3f, 12f, 10f)
                .texOffs(76, 16).addBox(-32.5f, -3f, -3f, 1f, 6f, 6f)
                .texOffs(90, 16).addBox(-19f, -6f, -5f, 3f, 12f, 10f)
                .texOffs(116, 16).addBox(-14f, -7f, -6f, 8f, 14f, 12f)
                .texOffs(156, 16).addBox(-15f, -6f, -5f, 1f, 12f, 10f)
                .texOffs(178, 16).addBox(-6f, -6f, -5f, 1f, 12f, 10f)
                .texOffs(200, 16).addBox(-5f, -8f, -6f, 12f, 15f, 12f)
                .texOffs(0, 43).addBox(-3f, -10f, -5f, 8f, 2f, 10f)
                .texOffs(36, 43).addBox(6f, -6f, -5f, 3f, 12f, 10f)
                .texOffs(62, 43).addBox(-2f, -12f, -1f, 2f, 2f, 2f)
                .texOffs(70, 43).addBox(2f, -11f, -4f, 2f, 2f, 2f)
                .texOffs(78, 43).addBox(6f, -11f, -1.5f, 5f, 3f, 3f)
                .texOffs(94, 43).addBox(5f, -10f, -2f, 2f, 4f, 4f)
                .texOffs(106, 43).addBox(-28f, -9f, -1f, 26f, 1f, 2f)
                .texOffs(162, 43).addBox(-24f, -8f, -1.5f, 2f, 4f, 3f)
                .texOffs(172, 43).addBox(-9f, -8f, -1.5f, 2f, 3f, 3f)
                .texOffs(182, 43).addBox(-9f, 6f, -1f, 1f, 6f, 2f)
                .texOffs(188, 43).addBox(-1f, 6f, -1f, 1f, 6f, 2f)
                .texOffs(194, 43).addBox(-9f, 12f, -1f, 9f, 1f, 2f)
                .texOffs(216, 43).addBox(-5f, 6f, -0.5f, 1f, 4f, 1f),
                PartPose.ZERO);
        PartDefinition glow = root.addOrReplaceChild("glow", CubeListBuilder.create()
                .texOffs(124, 65).addBox(-32.2f, -2f, -2f, 1f, 4f, 4f)
                .texOffs(134, 65).addBox(-10f, -2f, -6.3f, 4f, 3f, 1f)
                .texOffs(144, 65).addBox(-10f, -2f, 5.3f, 4f, 3f, 1f),
                PartPose.ZERO);
        PartDefinition grip = body.addOrReplaceChild("grip", CubeListBuilder.create()
                .texOffs(220, 43).addBox(-3f, 0f, -3f, 7f, 16f, 6f)
                .texOffs(0, 65).addBox(-3.5f, 1f, -3.5f, 8f, 3f, 7f)
                .texOffs(30, 65).addBox(-3.5f, 6f, -3.5f, 8f, 3f, 7f)
                .texOffs(60, 65).addBox(-3.5f, 11f, -3.5f, 8f, 3f, 7f)
                .texOffs(90, 65).addBox(-4f, 16f, -4f, 9f, 2f, 8f),
                PartPose.offsetAndRotation(3f, 6f, 0f, 0f, 0f, -0.28f));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        body.render(pose, buffer, light, overlay, color); // includes the grip, which hangs off the body
        glow.render(pose, buffer, FULL_BRIGHT, overlay, color);
    }
}
