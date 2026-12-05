package com.firelight.hoverboard.mixin;

import com.firelight.hoverboard.HoverboardEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void firelight$surfPose(LivingEntity entity, float limbSwing, float limbSwingAmount,
                                    float ageInTicks, float netHeadYaw, float headPitch,
                                    CallbackInfo ci) {
        if (!(entity.getVehicle() instanceof HoverboardEntity board)) return;

        HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
        float speed = (float) Math.min(1.0, board.visualSpeed);

        float spread = 0.65f + speed * 0.12f;
        float drop = 12.0f * (1.0f - Mth.cos(spread));
        m.head.y += drop;
        m.body.y += drop;
        m.rightArm.y += drop;
        m.leftArm.y += drop;
        m.rightLeg.y += drop;
        m.leftLeg.y += drop;
        m.hat.copyFrom(m.head);

        m.rightLeg.xRot = -0.2f; m.rightLeg.zRot = spread;
        m.leftLeg.xRot  =  0.2f; m.leftLeg.zRot  = -spread;

        float swing = m.attackTime > 0.0f ? Mth.sin(m.attackTime * Mth.PI) : 0.0f;
        float k = 1.0f - 0.6f * swing;
        float sway = Mth.sin(ageInTicks * 0.12f) * 0.05f;
        firelight$applyArm(m.rightArm, m.rightArmPose, -0.25f, 0.8f + sway, k);
        firelight$applyArm(m.leftArm, m.leftArmPose, -0.10f, -0.55f - sway, k);
    }

    private static void firelight$applyArm(ModelPart arm, HumanoidModel.ArmPose pose, float x, float z, float k) {
        if (pose != HumanoidModel.ArmPose.EMPTY && pose != HumanoidModel.ArmPose.ITEM) return;
        float strength = (pose == HumanoidModel.ArmPose.ITEM ? 0.6f : 1.0f) * k;
        arm.xRot += x * strength;
        arm.zRot += z * strength;
    }
}
