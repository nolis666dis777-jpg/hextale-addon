package com.firelight.hoverboard.mixin;

import com.firelight.hoverboard.HoverboardEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses riders in a surf stance after vanilla has posed the model. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void firelight$surfPose(LivingEntity entity, float limbSwing, float limbSwingAmount,
                                    float ageInTicks, float netHeadYaw, float headPitch,
                                    CallbackInfo ci) {
        if (!(entity.getVehicle() instanceof HoverboardEntity)) return;

        HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
        // Feet apart along the board. If a limb swings the wrong way, flip its sign.
        m.rightLeg.xRot = 0.0f;  m.rightLeg.zRot = 0.30f;
        m.leftLeg.xRot  = 0.0f;  m.leftLeg.zRot  = -0.30f;
        // Arms out for balance
        m.rightArm.xRot = 0.0f;  m.rightArm.zRot = 1.1f;
        m.leftArm.xRot  = 0.0f;  m.leftArm.zRot  = -1.1f;
    }
}
