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

/** Ekko's mask: a head-only armor model. White owl-like mask, gold crown and jaw, side fins. */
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
                .texOffs(0, 0).addBox(-4.5f, -8.5f, -5.5f, 9f, 6f, 1f)
                .texOffs(20, 0).addBox(-5f, -9.5f, -6f, 10f, 2f, 2f)
                .texOffs(44, 0).addBox(-1f, -8f, -6.5f, 2f, 6f, 1f)
                .texOffs(50, 0).addBox(-0.5f, -2f, -7f, 1f, 2f, 1f)
                .texOffs(54, 0).addBox(-3.5f, -6.5f, -5.7f, 2f, 2f, 1f)
                .texOffs(0, 7).addBox(1.5f, -6.5f, -5.7f, 2f, 2f, 1f)
                .texOffs(6, 7).addBox(-5f, -10f, -5f, 10f, 2f, 10f)
                .texOffs(46, 7).addBox(-1.5f, -11f, -6f, 3f, 1f, 1f)
                .texOffs(0, 19).addBox(-5.5f, -8f, -4f, 1f, 6f, 8f)
                .texOffs(18, 19).addBox(4.5f, -8f, -4f, 1f, 6f, 8f)
                .texOffs(36, 19).addBox(-5f, -2.5f, -6f, 10f, 1f, 2f),
                PartPose.ZERO);
        // Side fins, tilted a little so they flare out like the originals
        head.addOrReplaceChild("fin_left", CubeListBuilder.create()
                .texOffs(0, 33).addBox(-3f, -0.5f, -1.5f, 3f, 1f, 3f),
                PartPose.offsetAndRotation(-5f, -8.5f, 0f, 0f, 0f, 0.35f));
        head.addOrReplaceChild("fin_left_low", CubeListBuilder.create()
                .texOffs(12, 33).addBox(-3f, -0.5f, -1f, 3f, 1f, 2f),
                PartPose.offsetAndRotation(-5f, -6f, 0f, 0f, 0f, 0.2f));
        head.addOrReplaceChild("fin_right", CubeListBuilder.create()
                .texOffs(22, 33).addBox(0f, -0.5f, -1.5f, 3f, 1f, 3f),
                PartPose.offsetAndRotation(5f, -8.5f, 0f, 0f, 0f, -0.35f));
        head.addOrReplaceChild("fin_right_low", CubeListBuilder.create()
                .texOffs(34, 33).addBox(0f, -0.5f, -1f, 3f, 1f, 2f),
                PartPose.offsetAndRotation(5f, -6f, 0f, 0f, 0f, -0.2f));

        // Only the head is drawn; everything else stays empty.
        for (String name : new String[]{"hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }
}
