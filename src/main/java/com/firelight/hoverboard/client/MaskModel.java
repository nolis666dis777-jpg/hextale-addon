package com.firelight.hoverboard.client;

import com.firelight.hoverboard.FirelightHoverboard;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Ekko's mask: a head-only armor model. White owl-like mask over a gold face plate, with large eye openings,
 * a notched gold crown, a V-shaped chin and two leaf-shaped fins on each side.
 */
public class MaskModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(FirelightHoverboard.MODID, "ekko_mask"), "main");

    public MaskModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5f, -7f, -4.6f, 9f, 7f, 1f)
                .texOffs(20, 0).addBox(-4f, -8.5f, -4.5f, 8f, 1f, 9f)
                .texOffs(54, 0).addBox(-2f, -10f, -5f, 1f, 2f, 1f)
                .texOffs(58, 0).addBox(1f, -10f, -5f, 1f, 2f, 1f)
                .texOffs(62, 0).addBox(-5f, -7.5f, -5.6f, 10f, 2f, 1f)
                .texOffs(84, 0).addBox(-5f, -5.5f, -5.6f, 2f, 3f, 1f)
                .texOffs(90, 0).addBox(3f, -5.5f, -5.6f, 2f, 3f, 1f)
                .texOffs(96, 0).addBox(-1f, -5.5f, -5.6f, 2f, 5f, 1f)
                .texOffs(102, 0).addBox(-0.5f, -5f, -6.6f, 1f, 4f, 1f)
                .texOffs(106, 0).addBox(-3f, -2.5f, -5.6f, 2f, 1f, 1f)
                .texOffs(112, 0).addBox(-2f, -1.5f, -5.6f, 1f, 1f, 1f)
                .texOffs(116, 0).addBox(1f, -2.5f, -5.6f, 2f, 1f, 1f)
                .texOffs(122, 0).addBox(1f, -1.5f, -5.6f, 1f, 1f, 1f)
                .texOffs(0, 10).addBox(-5f, -2.5f, -5.6f, 2f, 2f, 1f)
                .texOffs(6, 10).addBox(3f, -2.5f, -5.6f, 2f, 2f, 1f)
                .texOffs(12, 10).addBox(-2.5f, -5f, -5f, 2f, 2f, 1f)
                .texOffs(18, 10).addBox(0.5f, -5f, -5f, 2f, 2f, 1f)
                .texOffs(24, 10).addBox(-4.5f, -1f, -5.6f, 9f, 1f, 1f)
                .texOffs(44, 10).addBox(-3f, 0f, -5.6f, 6f, 1f, 1f)
                .texOffs(58, 10).addBox(-1.5f, 1f, -5.6f, 3f, 1f, 1f)
                .texOffs(66, 10).addBox(-5.5f, -6f, -4f, 1f, 5f, 7f)
                .texOffs(82, 10).addBox(4.5f, -6f, -4f, 1f, 5f, 7f),
                PartPose.ZERO);
        PartDefinition fin_l = head.addOrReplaceChild("fin_l", CubeListBuilder.create()
                .texOffs(98, 10).addBox(-4f, -1f, -1.5f, 4f, 2f, 3f),
                PartPose.offsetAndRotation(-4.5f, -7f, -1f, 0f, 0f, 0.6f));
        PartDefinition fin_ll = head.addOrReplaceChild("fin_ll", CubeListBuilder.create()
                .texOffs(112, 10).addBox(-4f, -1f, -1f, 4f, 2f, 2f),
                PartPose.offsetAndRotation(-5f, -4f, -1f, 0f, 0f, 0.25f));
        PartDefinition fin_r = head.addOrReplaceChild("fin_r", CubeListBuilder.create()
                .texOffs(0, 22).addBox(0f, -1f, -1.5f, 4f, 2f, 3f),
                PartPose.offsetAndRotation(4.5f, -7f, -1f, 0f, 0f, -0.6f));
        PartDefinition fin_rl = head.addOrReplaceChild("fin_rl", CubeListBuilder.create()
                .texOffs(14, 22).addBox(0f, -1f, -1f, 4f, 2f, 2f),
                PartPose.offsetAndRotation(5f, -4f, -1f, 0f, 0f, -0.25f));

        // Only the head is drawn; everything else stays empty.
        for (String name : new String[]{"hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 128, 128);
    }
}
